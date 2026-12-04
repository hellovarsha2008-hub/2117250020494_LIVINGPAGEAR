package com.livingpage.ar.data.model;

import java.io.Serializable;

public class SubStructure implements Serializable {
    private String name;
    private String hint;
    private String description;

    public SubStructure() {}

    public SubStructure(String name, String hint, String description) {
        this.name = name;
        this.hint = hint;
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getHint() {
        return hint != null ? hint : "";
    }

    public void setHint(String hint) {
        this.hint = hint;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
