package com.despensaisabel.pos.model;

import java.nio.file.Path;

public record ArcaCsrBundle(
        Path privateKeyPath,
        Path csrPath) {
}
