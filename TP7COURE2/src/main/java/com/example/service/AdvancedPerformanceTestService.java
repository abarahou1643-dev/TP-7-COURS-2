package com.example.service;

import com.example.model.Auteur;
import com.example.model.Livre;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;

import javax.persistence.*;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class AdvancedPerformanceTestService {

    private final EntityManagerFactory emf;

    public AdvancedPerformanceTestService(EntityManagerFactory emf) {
        this.emf = emf;
    }

    public PerformanceMetrics executeTest(Runnable test, String testName) {
        resetStatistics();

        long startTime = System.nanoTime();
        test.run();
        long endTime = System.nanoTime();

        long duration = TimeUnit.NANOSECONDS.toMillis(endTime - startTime);

        Session session = emf.createEntityManager().unwrap(Session.class);
        Statistics stats = session.getSessionFactory().getStatistics();

        return new PerformanceMetrics(testName, duration, stats);
    }

    public void resetStatistics() {
        Session session = emf.createEntityManager().unwrap(Session.class);
        Statistics stats = session.getSessionFactory().getStatistics();
        stats.clear();
    }

    // Test avec Batch Fetching
    public void testBatchFetching() {
        EntityManager em = emf.createEntityManager();
        try {
            // Configuration du batch fetching dans les entités
            List<Auteur> auteurs = em.createQuery(
                            "SELECT a FROM Auteur a", Auteur.class)
                    .getResultList();

            for (Auteur auteur : auteurs) {
                System.out.println("Auteur: " + auteur.getNom());
                // Hibernate va charger les livres par batch
                for (Livre livre : auteur.getLivres()) {
                    System.out.println("  - " + livre.getTitre());
                }
            }
        } finally {
            em.close();
        }
    }

    // Test avec Subselect Fetching
    public void testSubselectFetching() {
        EntityManager em = emf.createEntityManager();
        try {
            List<Auteur> auteurs = em.createQuery(
                            "SELECT a FROM Auteur a WHERE SIZE(a.livres) > 5", Auteur.class)
                    .getResultList();

            // La première accès aux livres charge tous les livres des auteurs sélectionnés
            if (!auteurs.isEmpty()) {
                auteurs.get(0).getLivres().size();
            }
        } finally {
            em.close();
        }
    }

    // Test de cache de collection
    public void testCollectionCache() {
        System.out.println("\n=== Test Cache de Collection ===");

        EntityManager em1 = emf.createEntityManager();
        try {
            Auteur auteur = em1.find(Auteur.class, 1L);
            // Charge la collection
            int livreCount = auteur.getLivres().size();
            System.out.println("Nombre de livres (premier accès): " + livreCount);
        } finally {
            em1.close();
        }

        EntityManager em2 = emf.createEntityManager();
        try {
            Auteur auteur = em2.find(Auteur.class, 1L);
            // Deuxième accès - devrait utiliser le cache de collection
            int livreCount = auteur.getLivres().size();
            System.out.println("Nombre de livres (deuxième accès): " + livreCount);
        } finally {
            em2.close();
        }
    }

    // Test de performance avec requêtes paramétrées
    public void testParameterizedQueries() {
        System.out.println("\n=== Test Requêtes Paramétrées ===");

        EntityManager em = emf.createEntityManager();
        try {
            // Première requête
            TypedQuery<Livre> query1 = em.createQuery(
                            "SELECT l FROM Livre l WHERE l.anneePublication > :annee", Livre.class)
                    .setParameter("annee", 1950);
            List<Livre> livres1 = query1.getResultList();
            System.out.println("Livres après 1950: " + livres1.size());

            // Deuxième requête avec paramètre différent
            TypedQuery<Livre> query2 = em.createQuery(
                            "SELECT l FROM Livre l WHERE l.anneePublication > :annee", Livre.class)
                    .setParameter("annee", 1900);
            List<Livre> livres2 = query2.getResultList();
            System.out.println("Livres après 1900: " + livres2.size());

        } finally {
            em.close();
        }
    }

    public static class PerformanceMetrics {
        private final String testName;
        private final long durationMs;
        private final Statistics statistics;

        public PerformanceMetrics(String testName, long durationMs, Statistics statistics) {
            this.testName = testName;
            this.durationMs = durationMs;
            this.statistics = statistics;
        }

        public void print() {
            System.out.println("\n=== " + testName + " ===");
            System.out.println("Durée: " + durationMs + "ms");
            System.out.println("Requêtes Hibernate exécutées: " + statistics.getQueryExecutionCount());
            System.out.println("Entités chargées: " + statistics.getEntityLoadCount());
            System.out.println("Collections chargées: " + statistics.getCollectionLoadCount());
            System.out.println("Second Level Cache Hits: " + statistics.getSecondLevelCacheHitCount());
            System.out.println("Second Level Cache Misses: " + statistics.getSecondLevelCacheMissCount());
            System.out.println("Query Cache Hits: " + statistics.getQueryCacheHitCount());
            System.out.println("Query Cache Misses: " + statistics.getQueryCacheMissCount());

            double hitRatio = calculateHitRatio();
            System.out.println("Cache Hit Ratio: " + String.format("%.2f", hitRatio * 100) + "%");
        }

        private double calculateHitRatio() {
            long hits = statistics.getSecondLevelCacheHitCount();
            long misses = statistics.getSecondLevelCacheMissCount();
            return (hits + misses) > 0 ? (double) hits / (hits + misses) : 0;
        }
    }
}