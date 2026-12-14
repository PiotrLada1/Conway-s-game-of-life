package com.example.demo;

import com.hazelcast.core.Hazelcast;
import com.hazelcast.core.HazelcastInstance;

public class HelperNode {
    public static void main(String[] args) {
        HazelcastInstance hz = Hazelcast.newHazelcastInstance(ClusterConfig.create());
        System.out.println("Helper joined cluster, members: " + hz.getCluster().getMembers());
        Runtime.getRuntime().addShutdownHook(new Thread(hz::shutdown));
    }
}
