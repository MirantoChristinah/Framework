package com.model;

public class Mapping {
    private String className;
    private String method;
    private Class<?>[] parameterTypes;

    public Mapping(String className, String method) {
        this(className, method, null);
    }

    public Mapping(String className, String method, Class<?>[] parameterTypes) {
        this.className = className;
        this.method = method;
        this.parameterTypes = parameterTypes == null ? null : parameterTypes.clone();
    }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public Class<?>[] getParameterTypes() {
        return parameterTypes == null ? null : parameterTypes.clone();
    }
}