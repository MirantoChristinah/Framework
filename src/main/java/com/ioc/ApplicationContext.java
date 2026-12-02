package com.ioc;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import com.annotation.*;

public class ApplicationContext {
    private final Map<Class<?>, Object> singletons = new HashMap<>();

    // Enregistre une classe en tant que singleton
    public void register(Class<?> clazz) throws Exception {
        if (!singletons.containsKey(clazz)) {
            Object instance = clazz.getDeclaredConstructor().newInstance();
            singletons.put(clazz, instance);
            injectDependencies(instance);
        }
    }


    // Enregistre une instance deja construite dans le conteneur IoC
    public void registerInstance(Class<?> clazz, Object instance) throws Exception {

        if (!clazz.isInstance(instance)) {
            throw new IllegalArgumentException(
                "L'instance ne correspond pas a la classe : " + clazz.getName()
            );
        }

        if (!singletons.containsKey(clazz)) {
            singletons.put(clazz, instance);
            injectDependencies(instance);
        }
    }


    // Injection de dependances par reflexion
    private void injectDependencies(Object instance) throws Exception {
        for (Field field : tousLesChamps(instance.getClass())) {
            if (field.isAnnotationPresent(Autowired.class)) {
                if (Modifier.isStatic(field.getModifiers())
                        || Modifier.isFinal(field.getModifiers())) {
                    throw new IllegalStateException(
                            "@Autowired ne peut pas cibler un champ static/final : "
                                    + field.getDeclaringClass().getName() + "."
                                    + field.getName()
                    );
                }

                Object dependency = getBean(field.getType());
                if (dependency != null) {
                    field.setAccessible(true);
                    field.set(instance, dependency);
                }
            }
        }
    }

    /**
     * Termine l'injection une fois tous les composants enregistres.
     * Les dependances peuvent ainsi etre declarees dans n'importe quel ordre.
     */
    public void initialize() throws Exception {
        for (Object instance : singletons.values()) {
            injectDependencies(instance);
        }

        for (Object instance : singletons.values()) {
            for (Field field : tousLesChamps(instance.getClass())) {
                if (field.isAnnotationPresent(Autowired.class)
                        && getBean(field.getType()) == null) {
                    throw new IllegalStateException(
                            "Dependance @Autowired introuvable ou ambigue : "
                                    + field.getType().getName() + " pour "
                                    + field.getDeclaringClass().getName() + "."
                                    + field.getName()
                    );
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    public <T> T getBean(Class<T> clazz) {
        Object exactMatch = singletons.get(clazz);
        if (exactMatch != null) {
            return (T) exactMatch;
        }

        List<Object> matches = new ArrayList<>();
        for (Map.Entry<Class<?>, Object> bean : singletons.entrySet()) {
            if (clazz.isAssignableFrom(bean.getKey())) {
                matches.add(bean.getValue());
            }
        }

        if (matches.size() > 1) {
            throw new IllegalStateException(
                    "Plusieurs beans correspondent au type " + clazz.getName()
            );
        }
        return matches.isEmpty() ? null : (T) matches.get(0);
    }

    public Map<Class<?>, Object> getAllBeans() {
        return singletons;
    }

    private List<Field> tousLesChamps(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type;
             current != null && current != Object.class;
             current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                fields.add(field);
            }
        }
        return fields;
    }
}