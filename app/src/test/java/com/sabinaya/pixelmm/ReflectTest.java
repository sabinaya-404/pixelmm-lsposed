package com.sabinaya.pixelmm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class ReflectTest {

    static class Parent {
        private int inheritedField;

        private String greet(String who) {
            return "hi " + who;
        }
    }

    static class Child extends Parent {
        private float strokeWidth;

        Child() {
        }

        Child(boolean unused) {
        }
    }

    @Test
    public void findClassReturnsTheNamedClass() {
        Class<?> found = Reflect.findClass(Child.class.getName(), Child.class.getClassLoader());

        assertSame(Child.class, found);
    }

    @Test
    public void findClassFailureNamesTheClassAndChainsTheCause() {
        Reflect.LookupException e = assertThrows(Reflect.LookupException.class,
                () -> Reflect.findClass("no.such.Class", Child.class.getClassLoader()));

        assertEquals("class no.such.Class", e.getMessage());
        assertNotNull(e.getCause());
    }

    @Test
    public void findFieldFindsOwnAndInheritedFields() throws Exception {
        Field own = Reflect.findField(Child.class, "strokeWidth");
        assertEquals(Child.class, own.getDeclaringClass());

        Field inherited = Reflect.findField(Child.class, "inheritedField");
        assertEquals(Parent.class, inherited.getDeclaringClass());
    }

    @Test
    public void findFieldMissingThrowsLookupException() {
        Reflect.LookupException e = assertThrows(Reflect.LookupException.class,
                () -> Reflect.findField(Child.class, "nope"));

        assertTrue(e.getMessage().contains(Child.class.getName() + "#nope"));
    }

    @Test
    public void findMethodFindsInheritedMethod() throws Exception {
        Method m = Reflect.findMethod(Child.class, "greet", String.class);

        assertEquals(Parent.class, m.getDeclaringClass());
        assertEquals("hi pixel", m.invoke(new Child(), "pixel"));
    }

    @Test
    public void findMethodMissingThrowsLookupException() {
        Reflect.LookupException e = assertThrows(Reflect.LookupException.class,
                () -> Reflect.findMethod(Child.class, "nope", String.class));

        assertTrue(e.getMessage().contains("#nope(java.lang.String)"));
    }

    @Test
    public void findConstructorReturnsAccessibleConstructor() throws Exception {
        Constructor<?> ctor = Reflect.findConstructor(Child.class, boolean.class);

        assertNotNull(ctor.newInstance(true));
    }

    @Test
    public void findConstructorMissingThrowsLookupException() {
        Reflect.LookupException e = assertThrows(Reflect.LookupException.class,
                () -> Reflect.findConstructor(Child.class, int.class));

        assertTrue(e.getMessage().contains(Child.class.getName() + "(int)"));
    }
}
