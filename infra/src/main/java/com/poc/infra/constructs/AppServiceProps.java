package com.poc.infra.constructs;

import software.amazon.awscdk.services.ecs.Cluster;
import software.amazon.awscdk.services.elasticloadbalancingv2.ApplicationListener;
import software.amazon.awscdk.services.rds.DatabaseInstance;

import java.util.List;

public class AppServiceProps {

    private final String serviceName;
    private final String imagePath;
    private final Cluster cluster;
    private final DatabaseInstance rdsInstance;
    private final ApplicationListener listener;   // null = primary service (creates ALB)
    private final List<String> pathPatterns;       // null for primary service
    private final int priority;                    // ALB rule priority for secondary services

    private AppServiceProps(Builder builder) {
        this.serviceName = builder.serviceName;
        this.imagePath = builder.imagePath;
        this.cluster = builder.cluster;
        this.rdsInstance = builder.rdsInstance;
        this.listener = builder.listener;
        this.pathPatterns = builder.pathPatterns;
        this.priority = builder.priority;
    }

    public String getServiceName() { return serviceName; }
    public String getImagePath() { return imagePath; }
    public Cluster getCluster() { return cluster; }
    public DatabaseInstance getRdsInstance() { return rdsInstance; }
    public ApplicationListener getListener() { return listener; }
    public List<String> getPathPatterns() { return pathPatterns; }
    public int getPriority() { return priority; }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String serviceName;
        private String imagePath;
        private Cluster cluster;
        private DatabaseInstance rdsInstance;
        private ApplicationListener listener;
        private List<String> pathPatterns;
        private int priority;

        public Builder serviceName(String serviceName) { this.serviceName = serviceName; return this; }
        public Builder imagePath(String imagePath) { this.imagePath = imagePath; return this; }
        public Builder cluster(Cluster cluster) { this.cluster = cluster; return this; }
        public Builder rdsInstance(DatabaseInstance rdsInstance) { this.rdsInstance = rdsInstance; return this; }
        public Builder listener(ApplicationListener listener) { this.listener = listener; return this; }
        public Builder pathPatterns(List<String> pathPatterns) { this.pathPatterns = pathPatterns; return this; }
        public Builder priority(int priority) { this.priority = priority; return this; }

        public AppServiceProps build() {
            return new AppServiceProps(this);
        }
    }
}
