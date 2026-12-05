package com.sabinaya.pixelmm;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import de.robv.android.xposed.XposedHelpers;

/**
 * Thin wrappers around {@link XposedHelpers} that name the exact class, field, method or
 * constructor lookup that failed, so a failed hook can be diagnosed from its log line alone.
 */
final class Reflect {

    private Reflect() {
    }

    /** A lookup that failed, with the attempted target as its message and the real cause chained. */
    static final class LookupException extends RuntimeException {

        LookupException(String target, Throwable cause) {
            super(target, cause);
        }
    }

    static Class<?> findClass(String name, ClassLoader cl) {
        try {
            return XposedHelpers.findClass(name, cl);
        } catch (Throwable t) {
            throw new LookupException("class " + name, t);
        }
    }

    static Field findField(Class<?> owner, String name) {
        try {
            return XposedHelpers.findField(owner, name);
        } catch (Throwable t) {
            throw new LookupException("field " + owner.getName() + "#" + name, t);
        }
    }

    static Method findMethod(Class<?> owner, String name, Class<?>... parameterTypes) {
        try {
            return XposedHelpers.findMethodExact(owner, name, parameterTypes);
        } catch (Throwable t) {
            throw new LookupException("method " + owner.getName() + "#" + name
                    + describe(parameterTypes), t);
        }
    }

    static void hookMethod(Class<?> owner, String name, Object... parameterTypesAndCallback) {
        try {
            XposedHelpers.findAndHookMethod(owner, name, parameterTypesAndCallback);
        } catch (Throwable t) {
            throw new LookupException("hook method " + owner.getName() + "#" + name
                    + describe(parameterTypesAndCallback), t);
        }
    }

    static void hookMethod(String className, ClassLoader cl, String name,
                           Object... parameterTypesAndCallback) {
        try {
            XposedHelpers.findAndHookMethod(className, cl, name, parameterTypesAndCallback);
        } catch (Throwable t) {
            throw new LookupException("hook method " + className + "#" + name
                    + describe(parameterTypesAndCallback), t);
        }
    }

    static void hookConstructor(String className, ClassLoader cl,
                                Object... parameterTypesAndCallback) {
        try {
            XposedHelpers.findAndHookConstructor(className, cl, parameterTypesAndCallback);
        } catch (Throwable t) {
            throw new LookupException("hook constructor " + className
                    + describe(parameterTypesAndCallback), t);
        }
    }

    /** Renders the type names in an Xposed argument list, ignoring the trailing callback. */
    private static String describe(Object[] parameterTypesAndCallback) {
        if (parameterTypesAndCallback == null || parameterTypesAndCallback.length == 0) {
            return "()";
        }
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < parameterTypesAndCallback.length - 1; i++) {
            if (i > 0) sb.append(", ");
            Object type = parameterTypesAndCallback[i];
            if (type instanceof String) {
                sb.append((String) type);
            } else if (type instanceof Class) {
                sb.append(((Class<?>) type).getName());
            } else {
                sb.append(type == null ? "null" : type.getClass().getName());
            }
        }
        return sb.append(')').toString();
    }

    private static String describe(Class<?>[] parameterTypes) {
        if (parameterTypes == null || parameterTypes.length == 0) return "()";
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < parameterTypes.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(parameterTypes[i] == null ? "null" : parameterTypes[i].getName());
        }
        return sb.append(')').toString();
    }
}
