package com.example.service;

import com.example.model.Auteur;
import com.example.model.Livre;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;

import javax.persistence.*;
import java.util.List;

public class PerformanceTestService {

    private final EntityManagerFactory emf;

    public PerformanceTestService(EntityManagerFactory emf) {
        this.emf = emf;
    }

    public void resetStatistics() {
        Session session = emf.createEntityManager().unwrap(Session.class);
        Statistics stats = session.getSessionFactory().getStatistics();
        stats.clear();
    }

    public void printStatistics(String testName) {
        Session session = emf.createEntityManager().unwrap(Session.class);
        Statistics stats = session.getSessionFactory().getStatistics();

        System.out.println("\n=== Statistiques pour " + testName + " ===");
        System.out.println("Requêtes exécutées: " + stats.getQueryExecutionCount());
        System.out.println("Temps d'exécution des requêtes: " + stats.getQueryExecutionMaxTime() + "ms");
        System.out.println("Entités chargées: " + stats.getEntityLoadCount());
        System.out.println("Collections chargées: " + stats.getCollectionLoadCount());
        System.out.println("Hits du cache de second niveau: " + stats.getSecondLevelCacheHitCount());
        System.out.println("Miss du cache de second niveau: " + stats.getSecondLevelCacheMissCount());
        System.out.println("Hits du cache de requête: " + stats.getQueryCacheHitCount());
        System.out.println("Miss du cache de requête: " + stats.getQueryCacheMissCount());

        double hitRatio = (stats.getSecondLevelCacheHitCount() + stats.getSecondLevelCacheMissCount() > 0) ?
                (double) stats.getSecondLevelCacheHitCount() / (stats.getSecondLevelCacheHitCount() + stats.getSecondLevelCacheMissCount()) : 0;
        System.out.println("Ratio de hit du cache: " + hitRatio);
    }

    // Test 1: Problème N+1 sans optimisation
    public void testN1Problem() {
        resetStatistics();
        long startTime = System.currentTimeMillis();

        EntityManager em = emf.createEntityManager();
        try {
            // Récupération de tous les auteurs
            List<Auteur> auteurs = em.createQuery("SELECT a FROM Auteur a", Auteur.class)
                    .getResultList();

            // Pour chaque auteur, accès à ses livres (génère des requêtes N+1)
            for (Auteur auteur : auteurs) {
                System.out.println("Auteur: " + auteur.getNom() + " " + auteur.getPrenom());
                System.out.println("Nombre de livres: " + auteur.getLivres().size());
            }

        } finally {
            em.close();
        }

        long endTime = System.currentTimeMillis();
        System.out.println("Temps d'exécution: " + (endTime - startTime) + "ms");
        printStatistics("Problème N+1 sans optimisation");
    }

    // Test 2: Résolution du problème N+1 avec JOIN FETCH
    public void testJoinFetch() {
        resetStatistics();
        long startTime = System.currentTimeMillis();

        EntityManager em = emf.createEntityManager();
        try {
            // Récupération des auteurs avec leurs livres en une seule requête
            List<Auteur> auteurs = em.createQuery(
                            "SELECT DISTINCT a FROM Auteur a LEFT JOIN FETCH a.livres", Auteur.class)
                    .getResultList();

            // Pour chaque auteur, accès à ses livres (déjà chargés)
            for (Auteur auteur : auteurs) {
                System.out.println("Auteur: " + auteur.getNom() + " " + auteur.getPrenom());
                System.out.println("Nombre de livres: " + auteur.getLivres().size());
            }

        } finally {
            em.close();
        }

        long endTime = System.currentTimeMillis();
        System.out.println("Temps d'exécution: " + (endTime - startTime) + "ms");
        printStatistics("Résolution avec JOIN FETCH");
    }

    // Test 3: Résolution du problème N+1 avec Entity Graphs
    public void testEntityGraph() {
        resetStatistics();
        long startTime = System.currentTimeMillis();

        EntityManager em = emf.createEntityManager();
        try {
            // Utilisation d'un entity graph nommé
            EntityGraph<?> graph = em.getEntityGraph("graph.Livre.categoriesEtAuteur");

            // Récupération des livres avec leurs catégories et auteurs en une seule requête
            List<Livre> livres = em.createQuery("SELECT l FROM Livre l", Livre.class)
                    .setHint("javax.persistence.fetchgraph", graph)
                    .getResultList();

            // Accès aux détails des livres
            for (Livre livre : livres) {
                System.out.println("Livre: " + livre.getTitre() + " (" + livre.getAnneePublication() + ")");
                System.out.println("  Auteur: " + livre.getAuteur().getNom() + " " + livre.getAuteur().getPrenom());
                System.out.println("  Catégories: " + livre.getCategories().size());
            }

        } finally {
            em.close();
        }

        long endTime = System.currentTimeMillis();
        System.out.println("Temps d'exécution: " + (endTime - startTime) + "ms");
        printStatistics("Résolution avec Entity Graphs");
    }

    // Test 4: Test amélioré du cache de second niveau
    public void testEnhancedSecondLevelCache() {
        System.out.println("\n=== TEST AMÉLIORÉ DU CACHE DE SECOND NIVEAU ===");

        // Premier accès - Miss du cache
        resetStatistics();
        System.out.println("\n1. Premier accès (miss du cache):");
        EntityManager em1 = emf.createEntityManager();
        try {
            Auteur auteur = em1.find(Auteur.class, 1L);
            System.out.println("Auteur trouvé: " + auteur.getNom() + " " + auteur.getPrenom());
            // Accès aux livres pour tester le cache de collection
            System.out.println("Nombre de livres: " + auteur.getLivres().size());
        } finally {
            em1.close();
        }
        printStatistics("Premier accès avec collection");

        // Deuxième accès - Hit du cache
        resetStatistics();
        System.out.println("\n2. Deuxième accès (hit du cache):");
        EntityManager em2 = emf.createEntityManager();
        try {
            Auteur auteur = em2.find(Auteur.class, 1L);
            System.out.println("Auteur trouvé: " + auteur.getNom() + " " + auteur.getPrenom());
            System.out.println("Nombre de livres: " + auteur.getLivres().size());
        } finally {
            em2.close();
        }
        printStatistics("Deuxième accès avec collection");

        // Test avec une autre session
        resetStatistics();
        System.out.println("\n3. Accès depuis une nouvelle session:");
        EntityManager em3 = emf.createEntityManager();
        try {
            Auteur auteur = em3.find(Auteur.class, 1L);
            System.out.println("Auteur trouvé: " + auteur.getNom() + " " + auteur.getPrenom());
        } finally {
            em3.close();
        }
        printStatistics("Accès nouvelle session");
    }

    // Test 5: Test du cache de requête
    public void testQueryCache() {
        System.out.println("\n=== TEST CACHE DE REQUÊTE ===");

        // Première exécution
        resetStatistics();
        System.out.println("\n1. Première exécution de la requête:");
        EntityManager em1 = emf.createEntityManager();
        try {
            TypedQuery<Auteur> query = em1.createQuery(
                            "SELECT a FROM Auteur a WHERE a.nom = :nom", Auteur.class)
                    .setParameter("nom", "Hugo")
                    .setHint("org.hibernate.cacheable", true);

            List<Auteur> auteurs = query.getResultList();
            for (Auteur auteur : auteurs) {
                System.out.println("Auteur trouvé: " + auteur.getNom());
            }
        } finally {
            em1.close();
        }
        printStatistics("Première exécution");

        // Deuxième exécution (même requête)
        resetStatistics();
        System.out.println("\n2. Deuxième exécution (cache de requête):");
        EntityManager em2 = emf.createEntityManager();
        try {
            TypedQuery<Auteur> query = em2.createQuery(
                            "SELECT a FROM Auteur a WHERE a.nom = :nom", Auteur.class)
                    .setParameter("nom", "Hugo")
                    .setHint("org.hibernate.cacheable", true);

            List<Auteur> auteurs = query.getResultList();
            for (Auteur auteur : auteurs) {
                System.out.println("Auteur trouvé: " + auteur.getNom());
            }
        } finally {
            em2.close();
        }
        printStatistics("Deuxième exécution");

        // Troisième exécution (paramètre différent)
        resetStatistics();
        System.out.println("\n3. Exécution avec paramètre différent:");
        EntityManager em3 = emf.createEntityManager();
        try {
            TypedQuery<Auteur> query = em3.createQuery(
                            "SELECT a FROM Auteur a WHERE a.nom = :nom", Auteur.class)
                    .setParameter("nom", "Asimov")
                    .setHint("org.hibernate.cacheable", true);

            List<Auteur> auteurs = query.getResultList();
            for (Auteur auteur : auteurs) {
                System.out.println("Auteur trouvé: " + auteur.getNom());
            }
        } finally {
            em3.close();
        }
        printStatistics("Paramètre différent");
    }

    // Test 6: Comparaison performances avec/sans cache
    public void testCachePerformanceComparison() {
        System.out.println("\n=== COMPARAISON PERFORMANCES CACHE ===");

        // Test sans cache
        System.out.println("\n1. Test SANS cache (100 accès):");
        resetStatistics();
        long startTimeWithoutCache = System.currentTimeMillis();

        for (int i = 0; i < 100; i++) {
            EntityManager em = emf.createEntityManager();
            try {
                // Désactiver le cache pour cette session
                em.unwrap(Session.class).setCacheMode(org.hibernate.CacheMode.IGNORE);
                Auteur auteur = em.find(Auteur.class, 1L);
                auteur.getLivres().size(); // Force le chargement
            } finally {
                em.close();
            }
        }

        long endTimeWithoutCache = System.currentTimeMillis();
        System.out.println("Temps SANS cache: " + (endTimeWithoutCache - startTimeWithoutCache) + "ms");
        printStatistics("Sans cache");

        // Test avec cache
        System.out.println("\n2. Test AVEC cache (100 accès):");
        resetStatistics();
        long startTimeWithCache = System.currentTimeMillis();

        for (int i = 0; i < 100; i++) {
            EntityManager em = emf.createEntityManager();
            try {
                Auteur auteur = em.find(Auteur.class, 1L);
                auteur.getLivres().size(); // Force le chargement
            } finally {
                em.close();
            }
        }

        long endTimeWithCache = System.currentTimeMillis();
        System.out.println("Temps AVEC cache: " + (endTimeWithCache - startTimeWithCache) + "ms");
        printStatistics("Avec cache");

        // Calcul de l'amélioration
        long timeWithout = endTimeWithoutCache - startTimeWithoutCache;
        long timeWith = endTimeWithCache - startTimeWithCache;
        double improvement = ((double) (timeWithout - timeWith) / timeWithout) * 100;

        System.out.println("\n📈 Amélioration avec le cache: " + String.format("%.2f", improvement) + "%");
    }
}