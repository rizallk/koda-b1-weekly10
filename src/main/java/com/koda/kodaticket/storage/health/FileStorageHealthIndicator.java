package com.koda.kodaticket.storage.health;

import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import com.koda.kodaticket.storage.config.FileStorageProperties;

@Component("fileStorage")
public class FileStorageHealthIndicator implements HealthIndicator {
  private final Path rootDirectory;

  public FileStorageHealthIndicator(FileStorageProperties properties) {
    this.rootDirectory = Path
        .of(properties.rootDirectory())
        .toAbsolutePath()
        .normalize();
  }

  @Override
  public Health health() {
    try {
      if (!Files.isDirectory(rootDirectory)) {
        return Health.down()
            .withDetail("reason", "Storage directory unavailable").build();
      }
      boolean readable = Files.isReadable(rootDirectory);

      boolean writeable = Files.isWritable(rootDirectory);

      if (!readable || !writeable) {
        return Health.down()
            .withDetail("readable", readable)
            .withDetail("writable", writeable)
            .build();
      }
      return Health.up()
          .withDetail("readable", true)
          .withDetail("writable", true)
          .build();
    } catch (SecurityException e) {
      return Health.down()
          .withDetail("reason", "Storage access denied")
          .build();
    }
  }
}
