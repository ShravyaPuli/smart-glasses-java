package com.synapsear;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * SynapseAR Java Application
 * 
 * Augmented Reality Healthcare Assistant - Java Implementation
 * Created by Shravya Puli
 * 
 * This is the main entry point for the SynapseAR Java application.
 * It provides healthcare monitoring, AR visualization, and alert systems
 * for elderly care and health management.
 */
@SpringBootApplication
@EnableScheduling
public class SynapseARApplication {

    public static void main(String[] args) {
        System.out.println("Starting SynapseAR Healthcare Assistant...");
        System.out.println("Created by Shravya Puli");
        System.out.println("GitHub: https://github.com/ShravyaPuli");
        
        SpringApplication.run(SynapseARApplication.class, args);
    }
}