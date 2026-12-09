package io.github.Nudgi.control.network.protocol;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;

import io.github.Nudgi.util.reflect.SealedWalker;

public class MessageVerify {
    @BeforeAll
    static void setup() {
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = -1;
        new HeadlessApplication(new ApplicationAdapter() {}, config);

        Gdx.gl = mock();
        Gdx.gl20 = mock();
    } 

    // inheritance hierarchy checks for final/sealed modifiers
    private void verifyHierarchy(Set<String> initErrors, Set<Class<? extends Message>> subclasses) {
        for (var element: subclasses) {
            if (Modifier.isAbstract(element.getModifiers())) {
                if (!element.isSealed()) {
                    initErrors.add("error: expected 'sealed' in abstract subclass declaration for " + element);
                }
            }
            else if (!Modifier.isFinal(element.getModifiers())) {
                initErrors.add("error: expected 'final' in concrete subclass declaration for " + element);
            }
        }
    }

    private Constructor<? extends Message> findConstructor(Class<? extends Message> clazz)
    throws NoSuchMethodException {
        return (clazz.getDeclaredConstructors().length == 1)
            ? clazz.getDeclaredConstructor()
            : clazz.getDeclaredConstructor(SourceContext.class, String[].class);
    }

    private void checkConstructor(Class<? extends Message> clazz, Set<String> initErrors) {
        try { findConstructor(clazz); }
        catch (NoSuchMethodException __) {
            initErrors.add("error: no matching constructor found for " + clazz
            + " (see Javadoc for constructor requirements)");
        }
    }

    private void checkErrors(Set<String> initErrors) {
        if (!initErrors.isEmpty()) {
            String msg = "";
            for (String error: initErrors) {
                msg += error + '\n';
            }
            if (initErrors.size() > 1) {
                msg = "\n" + initErrors.size() + " errors\n" + msg;
            }
            // killer queen, daisan no bakudan: bites za dusto
            fail(msg);
        }
    } 

    @Test 
    void verifyMessageInvariants() {
        Set<String> initErrors = new HashSet<>();
        var subclasses = SealedWalker.walkHierarchy(Message.class);
        subclasses.remove(Message.class);
    
        verifyHierarchy(initErrors, subclasses);

        for (Class<? extends Message> clazz: subclasses) {
            checkConstructor(clazz, initErrors);
        }
        checkErrors(initErrors);
    }
}
