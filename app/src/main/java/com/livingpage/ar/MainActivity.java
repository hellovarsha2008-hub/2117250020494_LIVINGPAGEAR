package com.livingpage.ar;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.livingpage.ar.data.AnatomyRepository;
import com.livingpage.ar.data.model.AnatomyTopic;
import com.livingpage.ar.ui.OrganAdapter;
import com.livingpage.ar.ui.OrganDetailSheet;

import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static final int CAMERA_PERMISSION_CODE = 1001;

    private RecyclerView rvOrganList;
    private MaterialButton btnLaunchAr;
    private AnatomyRepository repository;
    private String pendingTopicId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = AnatomyRepository.getInstance(this);

        btnLaunchAr = findViewById(R.id.btnLaunchAr);
        rvOrganList = findViewById(R.id.rvOrganList);

        rvOrganList.setLayoutManager(new LinearLayoutManager(this));
        List<AnatomyTopic> topics = repository.getAllTopics();

        OrganAdapter adapter = new OrganAdapter(topics, new OrganAdapter.OnItemClickListener() {
            @Override
            public void onViewDetails(AnatomyTopic topic) {
                OrganDetailSheet.newInstance(topic).show(getSupportFragmentManager(), "details");
            }

            @Override
            public void onQuickScan(AnatomyTopic topic) {
                checkAndStartAr(topic != null ? topic.getId() : null);
            }
        });
        rvOrganList.setAdapter(adapter);

        btnLaunchAr.setOnClickListener(v -> checkAndStartAr(null));
    }

    private void checkAndStartAr(String topicId) {
        this.pendingTopicId = topicId;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
        } else {
            launchArActivity(topicId);
        }
    }

    private void launchArActivity(String topicId) {
        Intent intent = new Intent(this, ArActivity.class);
        if (topicId != null) {
            intent.putExtra("TARGET_TOPIC_ID", topicId);
        }
        startActivity(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchArActivity(pendingTopicId);
            } else {
                Toast.makeText(this, getString(R.string.permission_camera_rationale), Toast.LENGTH_LONG).show();
            }
        }
    }
}
