package com.livingpage.ar.data.model;

import java.io.Serializable;
import java.util.List;

public class AnatomyTopic implements Serializable {
    private String id;
    private String name;
    private String system;
    private String imageFileName;
    private String modelFileName;
    private float physicalWidthMeters;
    private String overview;
    private String primaryFunction;
    private List<String> vitalFacts;
    private List<SubStructure> subStructures;

    public AnatomyTopic() {}

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSystem() {
        return system;
    }

    public void setSystem(String system) {
        this.system = system;
    }

    public String getImageFileName() {
        return imageFileName;
    }

    public void setImageFileName(String imageFileName) {
        this.imageFileName = imageFileName;
    }

    public String getModelFileName() {
        return modelFileName;
    }

    public void setModelFileName(String modelFileName) {
        this.modelFileName = modelFileName;
    }

    public float getPhysicalWidthMeters() {
        return physicalWidthMeters > 0 ? physicalWidthMeters : 0.15f;
    }

    public void setPhysicalWidthMeters(float physicalWidthMeters) {
        this.physicalWidthMeters = physicalWidthMeters;
    }

    public String getOverview() {
        return overview;
    }

    public void setOverview(String overview) {
        this.overview = overview;
    }

    public String getPrimaryFunction() {
        return primaryFunction;
    }

    public void setPrimaryFunction(String primaryFunction) {
        this.primaryFunction = primaryFunction;
    }

    public List<String> getVitalFacts() {
        return vitalFacts;
    }

    public void setVitalFacts(List<String> vitalFacts) {
        this.vitalFacts = vitalFacts;
    }

    public List<SubStructure> getSubStructures() {
        return subStructures;
    }

    public void setSubStructures(List<SubStructure> subStructures) {
        this.subStructures = subStructures;
    }
}
