package com.poc.infra.constructs;

import software.amazon.awscdk.services.ec2.Vpc;
import software.constructs.Construct;

public class NetworkConstruct extends Construct {

    private final Vpc vpc;

    public NetworkConstruct(final Construct scope, final String id) {
        super(scope, id);

        this.vpc = Vpc.Builder.create(this, "Vpc")
                .maxAzs(2)
                .build();
    }

    public Vpc getVpc() {
        return vpc;
    }
}
