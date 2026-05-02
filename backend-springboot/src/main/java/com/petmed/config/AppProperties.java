package com.petmed.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String storageDir = "../storage";
    private final Yolo yolo = new Yolo();

    public String getStorageDir() {
        return storageDir;
    }

    public void setStorageDir(String storageDir) {
        this.storageDir = storageDir;
    }

    public Yolo getYolo() {
        return yolo;
    }

    public static class Yolo {
        private String modelPath = "";
        private String device = "";
        private String models = "";
        private String modelDir = "";
        private String pythonExecutable = "D:/Anaconda3/envs/py312/python.exe";
        private String scriptPath = "scripts/yolo_bridge.py";

        public String getModelPath() {
            return modelPath;
        }

        public void setModelPath(String modelPath) {
            this.modelPath = modelPath;
        }

        public String getDevice() {
            return device;
        }

        public void setDevice(String device) {
            this.device = device;
        }

        public String getModels() {
            return models;
        }

        public void setModels(String models) {
            this.models = models;
        }

        public String getModelDir() {
            return modelDir;
        }

        public void setModelDir(String modelDir) {
            this.modelDir = modelDir;
        }

        public String getPythonExecutable() {
            return pythonExecutable;
        }

        public void setPythonExecutable(String pythonExecutable) {
            this.pythonExecutable = pythonExecutable;
        }

        public String getScriptPath() {
            return scriptPath;
        }

        public void setScriptPath(String scriptPath) {
            this.scriptPath = scriptPath;
        }
    }
}
