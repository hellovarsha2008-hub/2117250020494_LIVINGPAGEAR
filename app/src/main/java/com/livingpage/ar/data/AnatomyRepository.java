package com.livingpage.ar.data;

import android.content.Context;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.livingpage.ar.data.model.AnatomyTopic;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AnatomyRepository {
    private static final String TAG = "AnatomyRepository";
    private static AnatomyRepository instance;

    private final List<AnatomyTopic> topics = new ArrayList<>();
    private final Map<String, AnatomyTopic> byImageName = new HashMap<>();
    private final Map<String, AnatomyTopic> byId = new HashMap<>();

    private AnatomyRepository(Context context) {
        loadData(context.getApplicationContext());
    }

    public static synchronized AnatomyRepository getInstance(Context context) {
        if (instance == null) {
            instance = new AnatomyRepository(context);
        }
        return instance;
    }

    private void loadData(Context context) {
        try (InputStream is = context.getAssets().open("anatomy_data.json");
             InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            
            Gson gson = new Gson();
            Type listType = new TypeToken<List<AnatomyTopic>>() {}.getType();
            List<AnatomyTopic> loaded = gson.fromJson(reader, listType);

            if (loaded != null) {
                topics.addAll(loaded);
                for (AnatomyTopic topic : topics) {
                    if (topic.getImageFileName() != null) {
                        byImageName.put(topic.getImageFileName(), topic);
                    }
                    if (topic.getId() != null) {
                        byId.put(topic.getId(), topic);
                    }
                }
            }
            Log.d(TAG, "Loaded " + topics.size() + " anatomy topics from assets.");
        } catch (Exception e) {
            Log.e(TAG, "Error loading anatomy_data.json", e);
        }
    }

    public List<AnatomyTopic> getAllTopics() {
        return topics;
    }

    public AnatomyTopic getByImageFileName(String fileName) {
        return byImageName.get(fileName);
    }

    public AnatomyTopic getById(String id) {
        return byId.get(id);
    }
}
