package com.sabinaya.pixelmm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.util.AttributeSet;

import com.android.systemui.MiPlaySeekBar;
import com.android.systemui.QSControlMiPlayDetailHeader;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedInterface.HookBuilder;

public class MiPlayHooksTest {

    private final List<String> logs = new ArrayList<>();
    private final ClassLoader appCl = MiPlayHooks.class.getClassLoader();
    private RecordingXposed xposed;

    @Before
    public void setUp() {
        MiPlayHooks.resetForTest();
        xposed = new RecordingXposed();
        Diag.setLogger(new Diag.Logger() {
            @Override
            public void log(String message) {
                logs.add(message);
            }

            @Override
            public void log(Throwable t) {
                logs.add(String.valueOf(t));
            }
        });
    }

    @After
    public void tearDown() {
        Diag.setLogger(null);
    }

    @Test
    public void installsBothHooksWhenAllClassesAreAvailable() {
        MiPlayHooks.installHooks(appCl, appCl, xposed.xposed());

        assertEquals(2, xposed.hooked.size());
        assertTrue(logs.stream().noneMatch(l -> l.contains(" failed ")));
        assertTrue(logs.stream().anyMatch(l -> l.contains("panel summary 2/2 attached")));
    }

    @Test
    public void installsSeekbarWhenPlayButtonClassesAreMissing() {
        ClassLoader pluginCl = blockingLoader(Set.of(
                "com.android.systemui.QSControlMiPlayDetailHeader"));

        MiPlayHooks.installHooks(appCl, pluginCl, xposed.xposed());

        assertEquals(1, xposed.hooked.size());
        assertTrue(isSeekbarConstructor(xposed.hooked.get(0)));
        assertTrue(logs.stream().anyMatch(l -> l.contains("panel summary 1/2 attached")));
        assertTrue(logs.stream().anyMatch(l -> l.contains("failed")
                && l.contains("QSControlMiPlayDetailHeader#updatePlayButton")));
    }

    @Test
    public void installsPlayButtonWhenSeekbarClassesAreMissing() {
        ClassLoader pluginCl = blockingLoader(Set.of("com.android.systemui.MiPlaySeekBar"));

        MiPlayHooks.installHooks(appCl, pluginCl, xposed.xposed());

        assertEquals(1, xposed.hooked.size());
        assertTrue(isPlayButtonMethod(xposed.hooked.get(0)));
        assertTrue(logs.stream().anyMatch(l -> l.contains("panel summary 1/2 attached")));
        assertTrue(logs.stream().anyMatch(l -> l.contains("failed")
                && l.contains("MiPlaySeekBar via plugin classloader")));
    }

    @Test
    public void installsNothingWhenBothPanelsAreMissing() {
        ClassLoader pluginCl = blockingLoader(Set.of(
                "com.android.systemui.MiPlaySeekBar",
                "com.android.systemui.QSControlMiPlayDetailHeader"));

        MiPlayHooks.installHooks(appCl, pluginCl, xposed.xposed());

        assertTrue(xposed.hooked.isEmpty());
        assertTrue(logs.stream().anyMatch(l -> l.contains("panel summary 0/2 attached")));
    }

    @Test
    public void installsNothingWhenSquigglyIsMissing() {
        ClassLoader appCl = blockingLoader(Set.of("com.android.systemui.media.SquigglyProgress"));

        MiPlayHooks.installHooks(appCl, appCl, xposed.xposed());

        assertTrue(xposed.hooked.isEmpty());
        assertTrue(logs.stream().anyMatch(l -> l.contains("panel summary 0/2 attached")));
    }

    @Test
    public void doesNotRegisterDuplicateHooksWhenInstalledTwice() {
        MiPlayHooks.installHooks(appCl, appCl, xposed.xposed());
        MiPlayHooks.installHooks(appCl, appCl, xposed.xposed());

        assertEquals(2, xposed.hooked.size());
        assertTrue(logs.stream().anyMatch(l -> l.contains("panel summary 2/2 attached")));
    }

    @Test
    public void installsThePlayButtonWhenSeekbarRegistrationFails() {
        Constructor<?> seekbarCtor = Reflect.findConstructor(
                MiPlaySeekBar.class, Context.class, AttributeSet.class, int.class);
        xposed.refused.add(seekbarCtor);

        MiPlayHooks.installHooks(appCl, appCl, xposed.xposed());

        assertEquals(1, xposed.hooked.size());
        assertTrue(isPlayButtonMethod(xposed.hooked.get(0)));
        assertTrue(logs.stream().anyMatch(l -> l.contains("panel summary 1/2 attached")));

        xposed.refused.clear();
        MiPlayHooks.installHooks(appCl, appCl, xposed.xposed());

        assertEquals(2, xposed.hooked.size());
        assertTrue(logs.stream().anyMatch(l -> l.contains("panel summary 2/2 attached")));
    }

    @Test
    public void installsTheSeekbarWhenPlayButtonRegistrationFails() {
        Method updatePlayButton = Reflect.findMethod(
                QSControlMiPlayDetailHeader.class, "updatePlayButton");
        xposed.refused.add(updatePlayButton);

        MiPlayHooks.installHooks(appCl, appCl, xposed.xposed());

        assertEquals(1, xposed.hooked.size());
        assertTrue(isSeekbarConstructor(xposed.hooked.get(0)));
        assertTrue(logs.stream().anyMatch(l -> l.contains("panel summary 1/2 attached")));
    }

    private static boolean isSeekbarConstructor(Executable executable) {
        return executable instanceof Constructor
                && ((Constructor<?>) executable).getDeclaringClass().getName()
                        .equals("com.android.systemui.MiPlaySeekBar");
    }

    private static boolean isPlayButtonMethod(Executable executable) {
        return executable instanceof Method
                && ((Method) executable).getName().equals("updatePlayButton");
    }

    private static ClassLoader blockingLoader(Set<String> blocked) {
        return new ClassLoader(MiPlayHooks.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve)
                    throws ClassNotFoundException {
                if (blocked.contains(name)) throw new ClassNotFoundException(name);
                return super.loadClass(name, resolve);
            }
        };
    }

    private static final class RecordingXposed {
        final List<Executable> hooked = new ArrayList<>();
        final Set<Executable> refused = new HashSet<>();

        XposedInterface xposed() {
            ClassLoader loader = MiPlayHooks.class.getClassLoader();
            return (XposedInterface) Proxy.newProxyInstance(loader,
                    new Class<?>[]{XposedInterface.class}, (proxy, method, args) -> {
                        if (!"hook".equals(method.getName())) {
                            throw new UnsupportedOperationException(method.getName());
                        }
                        Executable executable = (Executable) args[0];
                        if (refused.contains(executable)) {
                            throw new IllegalStateException("hook refused: " + executable);
                        }
                        hooked.add(executable);
                        return (HookBuilder) Proxy.newProxyInstance(loader,
                                new Class<?>[]{HookBuilder.class},
                                (builderProxy, builderMethod, builderArgs) -> null);
                    });
        }
    }
}