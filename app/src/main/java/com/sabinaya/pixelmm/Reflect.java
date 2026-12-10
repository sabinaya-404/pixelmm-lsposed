package com.sabinaya.pixelmm;

import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import io.github.libxposed.api.XposedInterface;

/**
 * Plain-reflection lookups plus modern hook installation. Every lookup names the exact
 * class, field, method or constructor that failed, so a failed hook can be diagnosed
 * from its log line alone.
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
            return Class.forName(name, false, cl);
        } catch (Throwable t) {
            throw new LookupException("class " + name, t);
        }
    }

    static Field findField(Class<?> owner, String name) {
        for (Class<?> k = owner; k != null; k = k.getSuperclass()) {
            try {
                Field f = k.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (Throwable ignored) {
            }
        }
        throw new LookupException("field " + owner.getName() + "#" + name,
                new NoSuchFieldException(name));
    }

    static Method findMethod(Class<?> owner, String name, Class<?>... parameterTypes) {
        for (Class<?> k = owner; k != null; k = k.getSuperclass()) {
            try {
                Method m = k.getDeclaredMethod(name, parameterTypes);
                m.setAccessible(true);
                return m;
            } catch (Throwable ignored) {
            }
        }
        throw new LookupException("method " + owner.getName() + "#" + name
                + describe(parameterTypes), new NoSuchMethodException(name));
    }

    static Constructor<?> findConstructor(Class<?> owner, Class<?>... parameterTypes) {
        try {
            Constructor<?> ctor = owner.getDeclaredConstructor(parameterTypes);
            ctor.setAccessible(true);
            return ctor;
        } catch (Throwable t) {
            throw new LookupException("constructor " + owner.getName()
                    + describe(parameterTypes), t);
        }
    }

    static XposedInterface.HookHandle hook(XposedInterface xposed, Executable executable,
                                           XposedInterface.Hooker hooker) {
        try {
            return xposed.hook(executable).intercept(hooker);
        } catch (Throwable t) {
            throw new LookupException("hook " + executable, t);
        }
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
