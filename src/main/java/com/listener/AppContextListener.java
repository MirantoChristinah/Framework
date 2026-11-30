package com.listener;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.ServletContext;

import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map; 
import java.io.InputStream;
import java.util.Properties;

import com.database.DatabaseManager;
import com.annotation.*;
import com.ioc.ApplicationContext;
import com.model.Mapping;
import com.model.UrlMethod;
import com.utils.RouteLoader;

@WebListener
public class AppContextListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext context = sce.getServletContext();

        String packageToScan = context.getInitParameter("packageControllers");
        String viewPrefix = context.getInitParameter("view-prefix");
        String viewSuffix = context.getInitParameter("view-suffix");

        if (packageToScan == null) packageToScan = "com.controller";
        if (viewPrefix == null) viewPrefix = "/WEB-INF/Views/";
        if (viewSuffix == null) viewSuffix = ".jsp";

        // Plusieurs paquets peuvent etre declares (ex : com.controller,com.repository)
        String[] packages = packageToScan.split(",");

        try {
            // -----------------------------------------------------
            // 2. CREATION DU CONTENEUR IOC (UNE SEULE FOIS)
            // -----------------------------------------------------
                        
            // Creation du conteneur IoC
            ApplicationContext appContext = new ApplicationContext();
            

            // Chargement de la configuration de la base de donnees
            Properties dbProperties = new Properties();

            try (InputStream input = context.getResourceAsStream(
                    "/WEB-INF/classes/db.properties")) {

                if (input == null) {
                    throw new RuntimeException(
                        "Fichier db.properties introuvable dans WEB-INF/classes"
                    );
                }

                dbProperties.load(input);
            }

            // Recuperation des parametres
            String driver = dbProperties.getProperty("db.driver");
            String url = dbProperties.getProperty("db.url");
            String username = dbProperties.getProperty("db.username");
            String password = dbProperties.getProperty("db.password", "");

            // Verification de la configuration
            if (driver == null || url == null || username == null) {
                throw new RuntimeException(
                    "Configuration de la base de donnees incomplete."
                );
            }

            // Creation du gestionnaire de base de donnees
            DatabaseManager databaseManager = new DatabaseManager(
                driver,
                url,
                username,
                password
            );

            // Test de connexion
            if (!databaseManager.testConnection()) {
                throw new RuntimeException(
                    "Impossible de se connecter a la base de donnees."
                );
            }

            // Enregistrement dans le conteneur IoC
            appContext.registerInstance(
                DatabaseManager.class,
                databaseManager
            );

            System.out.println("[DATABASE] Connexion a la base reussie !");

            // Scan des classes de tous les paquets configures
            List<Class<?>> allClasses = new ArrayList<>();
            for (String pkg : packages) {
                String p = pkg.trim();
                if (!p.isEmpty()) {
                    allClasses.addAll(scanPackage(p));
                }
            }


            // Enregistrer d'abord les Repository, puis Service, puis Controller
            for (Class<?> cls : allClasses) {
                if (cls.isAnnotationPresent(Repository.class)) {
                    appContext.register(cls);
                    System.out.println("[IOC] Repository enregistre : " + cls.getName());
                }
            }
            for (Class<?> cls : allClasses) {
                if (cls.isAnnotationPresent(Service.class)) {
                    appContext.register(cls);
                    System.out.println("[IOC] Service enregistre : " + cls.getName());
                }
            }
            for (Class<?> cls : allClasses) {
                if (cls.isAnnotationPresent(AnnotationController.class)) {
                    appContext.register(cls);
                    System.out.println("[IOC] Controller enregistre : " + cls.getName());
                }
            }

            context.setAttribute("appContext", appContext);

            // -----------------------------------------------------
            // 3. CONSTRUCTION DES ROUTES
            // -----------------------------------------------------
            Map<UrlMethod, Mapping> mappingUrls = new HashMap<>();
            for (String pkg : packages) {
                String p = pkg.trim();
                if (!p.isEmpty()) {
                    RouteLoader.buildRoutingTable(p, mappingUrls);
                }
            }
            context.setAttribute("mesRoutes", mappingUrls);

            // -----------------------------------------------------
            // 4. STOCKAGE DES VUES
            // -----------------------------------------------------
            context.setAttribute("view-prefix", viewPrefix);
            context.setAttribute("view-suffix", viewSuffix);

            System.out.println("[INFO] Conteneur IoC, routes et vues charges avec succes !");

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Erreur lors de l'initialisation du framework", e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        System.out.println("[INFO] Application arretee.");
    }

    // -----------------------------------------------------
    // SCAN RECURSIF
    // -----------------------------------------------------
    private List<Class<?>> scanPackage(String packageName) throws Exception {
        List<Class<?>> classes = new ArrayList<>();
        String path = packageName.replace('.', '/');
        URL resource = Thread.currentThread().getContextClassLoader().getResource(path);

        if (resource == null) return classes;

        File directory = new File(resource.getFile());
        scanDirectory(directory, packageName, classes);
        return classes;
    }

    private void scanDirectory(File directory, String packageName, List<Class<?>> classes)
            throws ClassNotFoundException {
        File[] files = directory.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory()) {
                scanDirectory(file, packageName + "." + file.getName(), classes);
            } else if (file.getName().endsWith(".class")) {
                String className = packageName + "."
                        + file.getName().substring(0, file.getName().length() - 6);
                classes.add(Class.forName(className));
            }
        }
    }
}
