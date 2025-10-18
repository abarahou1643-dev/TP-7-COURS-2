package com.example;

import com.example.service.DataInitService;
import com.example.service.PerformanceTestService;

import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;

public class App {
    public static void main(String[] args) {
        // Création de l'EntityManagerFactory
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("hibernate-performance");

        try {
            // Initialisation des données
            DataInitService dataInitService = new DataInitService(emf);
            dataInitService.initData();

            // Service de test de performance
            PerformanceTestService performanceTestService = new PerformanceTestService(emf);

            // Tests de performance
            System.out.println("\n\n=== TEST 1: PROBLÈME N+1 SANS OPTIMISATION ===");
            performanceTestService.testN1Problem();

            System.out.println("\n\n=== TEST 2: RÉSOLUTION AVEC JOIN FETCH ===");
            performanceTestService.testJoinFetch();

            System.out.println("\n\n=== TEST 3: RÉSOLUTION AVEC ENTITY GRAPHS ===");
            performanceTestService.testEntityGraph();

            System.out.println("\n\n=== TEST 4: CACHE DE SECOND NIVEAU AMÉLIORÉ ===");
            performanceTestService.testEnhancedSecondLevelCache();

            System.out.println("\n\n=== TEST 5: CACHE DE REQUÊTE ===");
            performanceTestService.testQueryCache();

            System.out.println("\n\n=== TEST 6: COMPARAISON PERFORMANCES CACHE ===");
            performanceTestService.testCachePerformanceComparison();

            System.out.println("\n\n  TP7 TERMINÉ AVEC SUCCÈS !");

        } finally {
            emf.close();
        }
    }
}