package org.qualitified.addons;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class LoadFileResult {

    public String filename;

    public int chunks_loaded;

    public String message;
}
