/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.configuration;

import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

import javax.sql.DataSource;
import java.io.IOException;
import java.util.Properties;

/**
 * Opens a JSch SSH tunnel when the {@code ssh} Spring profile is active
 * (i.e. {@code ssh.tunnel.enabled=true}).
 *
 * <h3>How it works</h3>
 * <ol>
 *   <li>The {@link #sshTunnelSession()} bean connects to the bastion host and
 *       creates a local-port-forward: {@code localhost:{localPort} → remoteHost:remotePort}.</li>
 *   <li>The {@link #dataSource()} bean is declared {@code @Primary} and
 *       {@code @DependsOn("sshTunnelSession")}, so Spring guarantees the tunnel is open
 *       before the JDBC pool attempts any connection.</li>
 *   <li>On application shutdown {@link DisposableBean#destroy()} gracefully disconnects
 *       the SSH session.</li>
 * </ol>
 *
 * <h3>Activation</h3>
 * <pre>
 *   # Alongside your main profile:
 *   ./mvnw spring-boot:run -Dspring-boot.run.profiles=local,ssh
 * </pre>
 *
 * <h3>Credentials</h3>
 * Fill in {@code application-ssh.properties} (copied from
 * {@code application-ssh.properties.example}).  That file is gitignored.
 */
@Slf4j
@Configuration
@ConditionalOnProperty(name = "ssh.tunnel.enabled", havingValue = "true")
@EnableConfigurationProperties(SshTunnelProperties.class)
public class SshTunnelConfig implements DisposableBean {

    private final SshTunnelProperties props;
    private final ResourceLoader resourceLoader;

    @Value("${spring.datasource.username}")
    private String dbUsername;

    @Value("${spring.datasource.password}")
    private String dbPassword;

    @Value("${spring.datasource.driver-class-name:com.mysql.cj.jdbc.Driver}")
    private String driverClassName;

    /** The database name extracted from the original datasource URL. */
    @Value("${spring.datasource.url}")
    private String originalDatasourceUrl;

    private volatile Session sshSession;

    @Autowired
    public SshTunnelConfig(SshTunnelProperties props, ResourceLoader resourceLoader) {
        this.props = props;
        this.resourceLoader = resourceLoader;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Tunnel Session Bean
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Opens the SSH tunnel and returns the connected JSch {@code Session}.
     * Spring will call this before creating the DataSource (via @DependsOn).
     */
    @Bean(name = "sshTunnelSession")
    public Session sshTunnelSession() throws JSchException, IOException {
        log.info("SSH Tunnel: connecting to {}@{}:{} ...",
                props.getUsername(), props.getHost(), props.getPort());

        JSch jsch = new JSch();
        configureAuthentication(jsch);

        Session session = jsch.getSession(props.getUsername(), props.getHost(), props.getPort());
        configureSession(session);
        session.connect();

        int assignedPort = session.setPortForwardingL(
                props.getLocalPort(),
                props.getRemoteHost(),
                props.getRemotePort()
        );
        this.sshSession = session;

        log.info("SSH Tunnel: established. Forwarding localhost:{} → {}:{}",
                assignedPort, props.getRemoteHost(), props.getRemotePort());
        return session;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Primary DataSource Bean (overrides auto-configured one)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Provides a {@link DataSource} that connects through the SSH tunnel.
     * {@code @DependsOn("sshTunnelSession")} guarantees the tunnel is open first.
     */
    @Bean
    @Primary
    @DependsOn("sshTunnelSession")
    public DataSource dataSource() {
        String tunnelUrl = buildTunnelUrl();
        log.info("SSH Tunnel DataSource URL: {}", tunnelUrl);

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(tunnelUrl);
        config.setUsername(dbUsername);
        config.setPassword(dbPassword);
        config.setDriverClassName(driverClassName);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(30_000);
        config.setIdleTimeout(600_000);
        config.setMaxLifetime(1_800_000);
        config.addDataSourceProperty("serverTimezone", "Asia/Kolkata");
        config.addDataSourceProperty("useSSL", "false");
        config.addDataSourceProperty("allowPublicKeyRetrieval", "true");

        return new HikariDataSource(config);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Shutdown
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public void destroy() {
        if (sshSession != null && sshSession.isConnected()) {
            sshSession.disconnect();
            log.info("SSH Tunnel: disconnected.");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Private helpers
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Configures JSch with either password or private-key authentication.
     */
    private void configureAuthentication(JSch jsch) throws JSchException, IOException {
        boolean hasKey = props.getPrivateKeyPath() != null
                && !props.getPrivateKeyPath().isBlank();
        boolean hasPassword = props.getPassword() != null
                && !props.getPassword().isBlank();

        if (hasKey) {
            Resource keyResource = resourceLoader.getResource(props.getPrivateKeyPath());
            byte[] keyBytes = keyResource.getInputStream().readAllBytes();
            byte[] passphrase = (props.getPrivateKeyPassphrase() != null
                    && !props.getPrivateKeyPassphrase().isBlank())
                    ? props.getPrivateKeyPassphrase().getBytes()
                    : null;
            jsch.addIdentity("ssh-tunnel-key", keyBytes, null, passphrase);
            log.info("SSH Tunnel: using private-key auth from {}", props.getPrivateKeyPath());
        } else if (hasPassword) {
            log.info("SSH Tunnel: using password auth");
            // password is set on the session, not the JSch instance
        } else {
            throw new IllegalStateException(
                    "SSH Tunnel: no authentication configured. "
                    + "Set ssh.tunnel.password or ssh.tunnel.private-key-path.");
        }
    }

    /**
     * Configures session-level options (StrictHostKeyChecking, password, timeouts).
     */
    private void configureSession(Session session) throws JSchException {
        Properties sessionConfig = new Properties();
        // Disable strict host-key checking for tunnelling convenience.
        // For production use, set to "yes" and provide a known_hosts file.
        sessionConfig.put("StrictHostKeyChecking", "no");
        session.setConfig(sessionConfig);
        session.setTimeout(15_000);

        boolean hasPassword = props.getPassword() != null
                && !props.getPassword().isBlank();
        if (hasPassword) {
            session.setPassword(props.getPassword());
        }
    }

    /**
     * Builds the JDBC URL that routes through the local tunnel port.
     * Preserves any query parameters from the original datasource URL
     * (e.g. serverTimezone, allowPublicKeyRetrieval).
     */
    private String buildTunnelUrl() {
        // The datasource URL in application-ssh.properties already points to
        // localhost:{localPort}/mill_mitra, so we can use it directly.
        // If it still points to the remote host, we override it here.
        String url = originalDatasourceUrl;
        if (!url.contains("localhost:" + props.getLocalPort())) {
            // Extract the DB name + query params from original URL and rebuild
            // jdbc:mysql://HOST:PORT/DB?params  →  jdbc:mysql://localhost:localPort/DB?params
            String afterScheme = url.replaceFirst("jdbc:mysql://[^/]+/", "");
            url = "jdbc:mysql://localhost:" + props.getLocalPort() + "/" + afterScheme;
        }
        return url;
    }
}

