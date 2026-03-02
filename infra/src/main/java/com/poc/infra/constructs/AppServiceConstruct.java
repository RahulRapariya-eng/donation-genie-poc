package com.poc.infra.constructs;

import software.amazon.awscdk.RemovalPolicy;
import software.amazon.awscdk.services.ec2.Port;
import software.amazon.awscdk.services.ecr.assets.Platform;
import software.amazon.awscdk.services.ecs.AssetImageProps;
import software.amazon.awscdk.services.ecs.AwsLogDriverProps;
import software.amazon.awscdk.services.ecs.ContainerDefinitionOptions;
import software.amazon.awscdk.services.ecs.ContainerImage;
import software.amazon.awscdk.services.ecs.FargateService;
import software.amazon.awscdk.services.ecs.FargateTaskDefinition;
import software.amazon.awscdk.services.ecs.LogDriver;
import software.amazon.awscdk.services.ecs.PortMapping;
import software.amazon.awscdk.services.ecs.Secret;
import software.amazon.awscdk.services.ecs.patterns.ApplicationLoadBalancedFargateService;
import software.amazon.awscdk.services.ecs.patterns.ApplicationLoadBalancedTaskImageOptions;
import software.amazon.awscdk.services.elasticloadbalancingv2.AddApplicationTargetsProps;
import software.amazon.awscdk.services.elasticloadbalancingv2.ApplicationListener;
import software.amazon.awscdk.services.elasticloadbalancingv2.HealthCheck;
import software.amazon.awscdk.services.elasticloadbalancingv2.IApplicationLoadBalancer;
import software.amazon.awscdk.services.elasticloadbalancingv2.ListenerCondition;
import software.amazon.awscdk.services.logs.LogGroup;
import software.amazon.awscdk.services.logs.RetentionDays;
import software.constructs.Construct;

import java.util.List;
import java.util.Map;

/**
 * Reusable CDK Construct for a Fargate-backed service.
 *
 * Primary service  (props.listener == null):
 *   Creates ApplicationLoadBalancedFargateService → owns the ALB.
 *   Call getListener() to pass to secondary services.
 *
 * Secondary service (props.listener != null):
 *   Creates FargateTaskDefinition + FargateService and attaches to the
 *   existing ALB listener via path-based routing.
 *
 * Adding a new service in the future requires only one new AppServiceConstruct
 * call in PocInfraStack with the appropriate pathPatterns and priority.
 */
public class AppServiceConstruct extends Construct {

    private ApplicationListener listener;
    private IApplicationLoadBalancer loadBalancer;

    public AppServiceConstruct(final Construct scope, final String id, final AppServiceProps props) {
        super(scope, id);

        // Shared: CloudWatch log group per service
        LogGroup logGroup = LogGroup.Builder.create(this, "LogGroup")
                .logGroupName("/ecs/poc-" + props.getServiceName())
                .retention(RetentionDays.ONE_WEEK)
                .removalPolicy(RemovalPolicy.DESTROY)
                .build();

        ContainerImage image = ContainerImage.fromAsset(props.getImagePath(),
                AssetImageProps.builder()
                        .platform(Platform.LINUX_AMD64)
                        .build());

        Map<String, String> envVars = Map.of(
                "SPRING_PROFILES_ACTIVE", "aws",
                "DB_HOST", props.getRdsInstance().getDbInstanceEndpointAddress(),
                "DB_PORT", props.getRdsInstance().getDbInstanceEndpointPort(),
                "DB_NAME", "pocdb"
        );

        Map<String, Secret> secrets = Map.of(
                "DB_USERNAME", Secret.fromSecretsManager(props.getRdsInstance().getSecret(), "username"),
                "DB_PASSWORD", Secret.fromSecretsManager(props.getRdsInstance().getSecret(), "password")
        );

        if (props.getListener() == null) {
            // ── Primary service: creates the ALB ─────────────────────────────
            ApplicationLoadBalancedFargateService albService =
                    ApplicationLoadBalancedFargateService.Builder.create(this, "FargateService")
                            .cluster(props.getCluster())
                            .cpu(512)
                            .memoryLimitMiB(1024)
                            .desiredCount(1)
                            .taskImageOptions(
                                    ApplicationLoadBalancedTaskImageOptions.builder()
                                            .image(image)
                                            .containerPort(8080)
                                            .environment(envVars)
                                            .secrets(secrets)
                                            .logDriver(LogDriver.awsLogs(AwsLogDriverProps.builder()
                                                    .logGroup(logGroup)
                                                    .streamPrefix("poc-" + props.getServiceName())
                                                    .build()))
                                            .build())
                            .publicLoadBalancer(true)
                            .build();

            albService.getTargetGroup().configureHealthCheck(
                    HealthCheck.builder().path("/actuator/health").build());

            props.getRdsInstance().getConnections().allowFrom(
                    albService.getService(), Port.tcp(5432),
                    "Allow " + props.getServiceName() + " to connect to RDS");

            this.listener = albService.getListener();
            this.loadBalancer = albService.getLoadBalancer();

        } else {
            // ── Secondary service: attaches to existing ALB ──────────────────
            FargateTaskDefinition taskDef = FargateTaskDefinition.Builder.create(this, "TaskDef")
                    .cpu(512)
                    .memoryLimitMiB(1024)
                    .build();

            taskDef.addContainer("Container",
                    ContainerDefinitionOptions.builder()
                            .image(image)
                            .portMappings(List.of(PortMapping.builder().containerPort(8080).build()))
                            .environment(envVars)
                            .secrets(secrets)
                            .logging(LogDriver.awsLogs(AwsLogDriverProps.builder()
                                    .logGroup(logGroup)
                                    .streamPrefix("poc-" + props.getServiceName())
                                    .build()))
                            .build());

            FargateService fargateService = FargateService.Builder.create(this, "FargateService")
                    .cluster(props.getCluster())
                    .taskDefinition(taskDef)
                    .desiredCount(1)
                    .build();

            props.getListener().addTargets(props.getServiceName() + "Target",
                    AddApplicationTargetsProps.builder()
                            .port(8080)
                            .targets(List.of(fargateService))
                            .conditions(List.of(ListenerCondition.pathPatterns(props.getPathPatterns())))
                            .priority(props.getPriority())
                            .healthCheck(HealthCheck.builder().path("/actuator/health").build())
                            .build());

            props.getRdsInstance().getConnections().allowFrom(
                    fargateService, Port.tcp(5432),
                    "Allow " + props.getServiceName() + " to connect to RDS");
        }
    }

    /** Returns the ALB listener — only available on the primary service. Pass to secondary services. */
    public ApplicationListener getListener() {
        return listener;
    }

    /** Returns the ALB — only available on the primary service. Use for the LoadBalancerURL output. */
    public IApplicationLoadBalancer getLoadBalancer() {
        return loadBalancer;
    }
}
