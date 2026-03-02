package com.poc.infra;

import com.poc.infra.constructs.AppServiceConstruct;
import com.poc.infra.constructs.AppServiceProps;
import com.poc.infra.constructs.DatabaseConstruct;
import com.poc.infra.constructs.NetworkConstruct;
import software.amazon.awscdk.CfnOutput;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.ecs.Cluster;
import software.constructs.Construct;

import java.util.List;

public class PocInfraStack extends Stack {

    public PocInfraStack(final Construct scope, final String id, final StackProps props) {
        super(scope, id, props);

        // ── Shared infrastructure ─────────────────────────────────────────────
        NetworkConstruct network = new NetworkConstruct(this, "Network");
        DatabaseConstruct db = new DatabaseConstruct(this, "Database", network.getVpc());
        Cluster cluster = Cluster.Builder.create(this, "PocCluster")
                .vpc(network.getVpc())
                .build();

        // ── Services ──────────────────────────────────────────────────────────
        // Primary service — creates the ALB; all other services attach to its listener
        AppServiceConstruct backend = new AppServiceConstruct(this, "Backend",
                AppServiceProps.builder()
                        .serviceName("backend")
                        .imagePath("../backend")
                        .cluster(cluster)
                        .rdsInstance(db.getRdsInstance())
                        .build());

        // Payment service — path-based routing via the backend's ALB
        new AppServiceConstruct(this, "Payment",
                AppServiceProps.builder()
                        .serviceName("payment")
                        .imagePath("../backend-payment")
                        .cluster(cluster)
                        .rdsInstance(db.getRdsInstance())
                        .listener(backend.getListener())
                        .pathPatterns(List.of("/api/v1/payments", "/api/v1/payments/*"))
                        .priority(1)
                        .build());

        // ── Adding a future service (e.g. user service): ─────────────────────
        // new AppServiceConstruct(this, "User",
        //         AppServiceProps.builder()
        //                 .serviceName("user")
        //                 .imagePath("../backend-user")
        //                 .cluster(cluster)
        //                 .rdsInstance(db.getRdsInstance())
        //                 .listener(backend.getListener())
        //                 .pathPatterns(List.of("/api/v1/users", "/api/v1/users/*"))
        //                 .priority(2)
        //                 .build());

        // ── Outputs ───────────────────────────────────────────────────────────
        CfnOutput.Builder.create(this, "LoadBalancerURL")
                .value("http://" + backend.getLoadBalancer().getLoadBalancerDnsName())
                .description("Application Load Balancer URL")
                .build();

        CfnOutput.Builder.create(this, "RdsEndpoint")
                .value(db.getRdsInstance().getDbInstanceEndpointAddress())
                .description("RDS Endpoint")
                .build();
    }
}
