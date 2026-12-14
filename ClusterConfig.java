package com.example.demo;

import com.hazelcast.config.Config;
import com.hazelcast.config.JoinConfig;
import com.hazelcast.config.NetworkConfig;
import com.hazelcast.config.TcpIpConfig;

public final class ClusterConfig {
    public static final String EXECUTOR_NAME = "grid-pool";

    private ClusterConfig() {}

    public static Config create() {
        String cluster = System.getProperty("gol.cluster", "gol-dev");
        String pub     = System.getProperty("gol.public");
        String members = System.getProperty("gol.members", "");
        int port       = Integer.getInteger("gol.port", 5701);

        Config cfg = new Config();
        cfg.setClusterName(cluster);

        NetworkConfig net = cfg.getNetworkConfig();
        net.setPort(port).setPortAutoIncrement(false);

        if (pub != null && !pub.trim().isEmpty()) {
            net.getInterfaces()
                    .setEnabled(true)
                    .addInterface(pub.trim());

            net.setPublicAddress(pub.trim() + ":" + port);
        }

        JoinConfig join = net.getJoin();
        join.getMulticastConfig().setEnabled(false);
        join.getAutoDetectionConfig().setEnabled(false);
        TcpIpConfig tcp = join.getTcpIpConfig().setEnabled(true);

        boolean any = false;
        for (String m : members.split(",")) {
            if (!m.trim().isEmpty()) {
                tcp.addMember(m.trim());
                any = true;
            }
        }
        if (!any) {
            tcp.addMember(pub != null && !pub.trim().isEmpty() ? pub.trim() + ":" + port : "127.0.0.1:" + port);
        }
        cfg.getExecutorConfig(EXECUTOR_NAME)
                .setPoolSize(Runtime.getRuntime().availableProcessors());
        return cfg;
    }
}
