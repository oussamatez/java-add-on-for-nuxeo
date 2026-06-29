package org.qualitified.addons;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AskResult {

    public String answer;

    public String filename;

    public List<String> sources;
}
