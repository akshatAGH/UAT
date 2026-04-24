/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * SSH tunnel configuration properties.
 * <p>
 * Bound from the {@code ssh.tunnel.*} namespace which lives in the gitignored
 * {@code application-ssh.properties} file (see {@code application-ssh.properties.example}
 * for a committed template).
 * <p>
 * Activate alongside any profile:
 * <pre>
 *   ./mvnw spring-boot:run -Dspring-boot.run.profiles=local,ssh
 * </pre>
 */
@Data
@ConfigurationProperties(prefix = "ssh.tunnel")
public class SshTunnelProperties {

    /** Whether SSH tunnelling is active. */
    private boolean enabled = false;

    // ─── Bastion / jump-host ────────────────────────────────────────────────

    /** Hostname or IP of the SSH bastion server. */
    private String host;

    /** SSH port on the bastion (default 22). */
    private int port = 22;

    /** SSH login username. */
    private String username;

    // ─── Authentication (password OR private key) ────────────────────────────

    /** SSH password. Leave blank to use private-key auth. */
    private String password;

    /**
     * Absolute path (or {@code classpath:} relative path) to the PEM private key.
     * Example: {@code /home/user/.ssh/id_rsa} or {@code classpath:ssh/id_rsa}.
     */
    private String privateKeyPath;

    /** Passphrase for the private key, if any. */
    private String privateKeyPassphrase;

    // ─── Port forwarding ────────────────────────────────────────────────────

    /** Remote DB host as seen FROM the bastion (commonly {@code 127.0.0.1}). */
    private String remoteHost = "127.0.0.1";

    /** Remote DB port (default 3306 for MySQL). */
    private int remotePort = 3306;

    /**
     * Local port to bind the forwarded tunnel.
     * The DataSource URL must reference {@code localhost:{localPort}}.
     * Default: 3307 (avoids conflict with a locally running MySQL on 3306).
     */
    private int localPort = 3307;
}

