package com.livingpage.ar.gl;

import android.content.Context;
import android.util.Log;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Pure Java glTF 2.0 Binary (.glb) 3D Mesh Loader for OpenGL ES 2.0.
 * Loads POSITION, NORMAL, COLOR_0 (or material baseColorFactor), and triangle indices
 * directly from app/src/main/assets/models/*.glb.
 */
public class GlbModelLoader {
    private static final String TAG = "GlbModelLoader";
    private static final int GLB_MAGIC = 0x46546C67;
    private static final int CHUNK_JSON = 0x4E4F534A;
    private static final int CHUNK_BIN = 0x004E4942;

    public static AnatomyMeshBuilder.MeshData loadFromAssets(Context context, String assetPath) {
        try (InputStream is = context.getAssets().open(assetPath)) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int read;
            while ((read = is.read(buf)) != -1) {
                baos.write(buf, 0, read);
            }
            byte[] data = baos.toByteArray();
            ByteBuffer bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);

            int magic = bb.getInt();
            int version = bb.getInt();
            int totalLength = bb.getInt();
            if (magic != GLB_MAGIC || version != 2) {
                Log.e(TAG, "Unsupported GLB header in " + assetPath);
                return null;
            }

            String jsonText = null;
            byte[] binChunk = null;

            while (bb.position() + 8 <= totalLength && bb.position() + 8 <= data.length) {
                int chunkLen = bb.getInt();
                int chunkType = bb.getInt();
                if (chunkType == CHUNK_JSON) {
                    byte[] jb = new byte[chunkLen];
                    bb.get(jb);
                    jsonText = new String(jb, "UTF-8");
                } else if (chunkType == CHUNK_BIN) {
                    binChunk = new byte[chunkLen];
                    bb.get(binChunk);
                } else {
                    bb.position(bb.position() + chunkLen);
                }
            }

            if (jsonText == null || binChunk == null) return null;

            JsonObject root = JsonParser.parseString(jsonText).getAsJsonObject();
            JsonArray accessors = root.getAsJsonArray("accessors");
            JsonArray bufferViews = root.getAsJsonArray("bufferViews");
            JsonArray meshes = root.getAsJsonArray("meshes");
            JsonArray materials = root.has("materials") ? root.getAsJsonArray("materials") : null;

            JsonObject prim = meshes.get(0).getAsJsonObject()
                    .getAsJsonArray("primitives").get(0).getAsJsonObject();
            JsonObject attrs = prim.getAsJsonObject("attributes");

            int posAccIdx = attrs.get("POSITION").getAsInt();
            int normAccIdx = attrs.has("NORMAL") ? attrs.get("NORMAL").getAsInt() : -1;
            int colAccIdx = attrs.has("COLOR_0") ? attrs.get("COLOR_0").getAsInt() : -1;
            int idxAccIdx = prim.get("indices").getAsInt();

            float[] fallbackColor = new float[]{0.85f, 0.35f, 0.45f, 1.0f};
            if (materials != null && prim.has("material")) {
                int matIdx = prim.get("material").getAsInt();
                JsonObject mat = materials.get(matIdx).getAsJsonObject();
                if (mat.has("pbrMetallicRoughness")) {
                    JsonObject pbr = mat.getAsJsonObject("pbrMetallicRoughness");
                    if (pbr.has("baseColorFactor")) {
                        JsonArray bcf = pbr.getAsJsonArray("baseColorFactor");
                        for (int i = 0; i < 4 && i < bcf.size(); i++) {
                            fallbackColor[i] = bcf.get(i).getAsFloat();
                        }
                    }
                }
            }

            ByteBuffer bin = ByteBuffer.wrap(binChunk).order(ByteOrder.LITTLE_ENDIAN);
            float[] positions = readVecFloat(bin, bufferViews, accessors, posAccIdx, 3);
            int vertCount = positions.length / 3;
            float[] normals = normAccIdx >= 0
                    ? readVecFloat(bin, bufferViews, accessors, normAccIdx, 3)
                    : new float[vertCount * 3];
            float[] colors = colAccIdx >= 0
                    ? readVecFloat(bin, bufferViews, accessors, colAccIdx, 4)
                    : null;
            short[] indices = readIndices(bin, bufferViews, accessors, idxAccIdx);

            float[] interleaved = new float[vertCount * 10];
            for (int i = 0; i < vertCount; i++) {
                int o = i * 10;
                interleaved[o] = positions[i * 3];
                interleaved[o + 1] = positions[i * 3 + 1];
                interleaved[o + 2] = positions[i * 3 + 2];
                interleaved[o + 3] = normals[i * 3];
                interleaved[o + 4] = normals[i * 3 + 1];
                interleaved[o + 5] = normals[i * 3 + 2];
                if (colors != null) {
                    interleaved[o + 6] = colors[i * 4];
                    interleaved[o + 7] = colors[i * 4 + 1];
                    interleaved[o + 8] = colors[i * 4 + 2];
                    interleaved[o + 9] = colors[i * 4 + 3];
                } else {
                    interleaved[o + 6] = fallbackColor[0];
                    interleaved[o + 7] = fallbackColor[1];
                    interleaved[o + 8] = fallbackColor[2];
                    interleaved[o + 9] = fallbackColor[3];
                }
            }

            Log.d(TAG, "Loaded GLB " + assetPath + " (" + vertCount + " verts, " + indices.length + " indices)");
            return new AnatomyMeshBuilder.MeshData(interleaved, indices);
        } catch (Exception e) {
            Log.e(TAG, "Failed to load GLB: " + assetPath, e);
            return null;
        }
    }

    private static int resolveBufferViewIndex(JsonObject acc, int accIdx) {
        if (acc.has("bufferView")) return acc.get("bufferView").getAsInt();
        if (acc.has("buffer")) return acc.get("buffer").getAsInt();
        return accIdx;
    }

    private static float[] readVecFloat(ByteBuffer bin, JsonArray views, JsonArray accessors, int accIdx, int expectedComps) {
        JsonObject acc = accessors.get(accIdx).getAsJsonObject();
        int bvIdx = resolveBufferViewIndex(acc, accIdx);
        int count = acc.get("count").getAsInt();
        int accOffset = acc.has("byteOffset") ? acc.get("byteOffset").getAsInt() : 0;

        JsonObject bv = views.get(bvIdx).getAsJsonObject();
        int bvOffset = bv.has("byteOffset") ? bv.get("byteOffset").getAsInt() : 0;
        int stride = bv.has("byteStride") ? bv.get("byteStride").getAsInt() : expectedComps * 4;

        String type = acc.get("type").getAsString();
        int actualComps = "VEC4".equals(type) ? 4 : ("VEC3".equals(type) ? 3 : expectedComps);

        float[] out = new float[count * expectedComps];
        int base = bvOffset + accOffset;
        for (int i = 0; i < count; i++) {
            int pos = base + i * stride;
            for (int c = 0; c < expectedComps; c++) {
                if (c < actualComps) {
                    out[i * expectedComps + c] = bin.getFloat(pos + c * 4);
                } else {
                    out[i * expectedComps + c] = 1.0f;
                }
            }
        }
        return out;
    }

    private static short[] readIndices(ByteBuffer bin, JsonArray views, JsonArray accessors, int accIdx) {
        JsonObject acc = accessors.get(accIdx).getAsJsonObject();
        int bvIdx = resolveBufferViewIndex(acc, accIdx);
        int count = acc.get("count").getAsInt();
        int compType = acc.get("componentType").getAsInt();
        int accOffset = acc.has("byteOffset") ? acc.get("byteOffset").getAsInt() : 0;

        JsonObject bv = views.get(bvIdx).getAsJsonObject();
        int bvOffset = bv.has("byteOffset") ? bv.get("byteOffset").getAsInt() : 0;
        int base = bvOffset + accOffset;

        short[] out = new short[count];
        if (compType == 5123) { // UNSIGNED_SHORT
            for (int i = 0; i < count; i++) {
                out[i] = bin.getShort(base + i * 2);
            }
        } else if (compType == 5125) { // UNSIGNED_INT
            for (int i = 0; i < count; i++) {
                out[i] = (short) bin.getInt(base + i * 4);
            }
        }
        return out;
    }
}
