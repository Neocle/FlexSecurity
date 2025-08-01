package fr.neocle.flexsecurity.utils;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.sql.Driver;
import java.sql.DriverManager;
import java.util.Map;
import java.util.logging.Logger;
import fr.neocle.flexsecurity.configs.LanguageManager;

public class DynamicClassLoader {
    private static final Logger logger = Logger.getLogger("FlexSecurity");
    private static URLClassLoader h2ClassLoader;

    public static boolean loadH2Driver(Path h2JarPath) {
        try {
            if (h2ClassLoader != null) {
                logger.info(LanguageManager.getMessageString("system.classloader.h2-driver-already-loaded"));
                return true;
            }

            URL[] urls = {h2JarPath.toUri().toURL()};
            h2ClassLoader = new URLClassLoader(urls, DynamicClassLoader.class.getClassLoader());

            Class<?> h2DriverClass = h2ClassLoader.loadClass("org.h2.Driver");
            Driver h2Driver = (Driver) h2DriverClass.newInstance();
            DriverManager.registerDriver(new DriverWrapper(h2Driver));

            logger.info(LanguageManager.getMessageString("system.classloader.h2-driver-loaded-success",
                    Map.of("path", h2JarPath.toString())));
            return true;

        } catch (Exception e) {
            logger.severe(LanguageManager.getMessageString("system.classloader.h2-driver-load-failed",
                    Map.of("message", e.getMessage())));
            return false;
        }
    }

    public static void unloadH2Driver() {
        if (h2ClassLoader != null) {
            try {
                h2ClassLoader.close();
                h2ClassLoader = null;
                logger.info(LanguageManager.getMessageString("system.classloader.h2-driver-unloaded"));
            } catch (IOException e) {
                logger.warning(LanguageManager.getMessageString("system.classloader.h2-classloader-close-failed",
                        Map.of("message", e.getMessage())));
            }
        }
    }

    private static class DriverWrapper implements Driver {
        private final Driver delegate;

        public DriverWrapper(Driver delegate) {
            this.delegate = delegate;
        }

        @Override
        public java.sql.Connection connect(String url, java.util.Properties info) throws java.sql.SQLException {
            return delegate.connect(url, info);
        }

        @Override
        public boolean acceptsURL(String url) throws java.sql.SQLException {
            return delegate.acceptsURL(url);
        }

        @Override
        public java.sql.DriverPropertyInfo[] getPropertyInfo(String url, java.util.Properties info) throws java.sql.SQLException {
            return delegate.getPropertyInfo(url, info);
        }

        @Override
        public int getMajorVersion() {
            return delegate.getMajorVersion();
        }

        @Override
        public int getMinorVersion() {
            return delegate.getMinorVersion();
        }

        @Override
        public boolean jdbcCompliant() {
            return delegate.jdbcCompliant();
        }

        @Override
        public java.util.logging.Logger getParentLogger() throws java.sql.SQLFeatureNotSupportedException {
            return delegate.getParentLogger();
        }
    }
}