package com.civicpulse.common.storage;

/** Metadata of a file that has been written to storage. Only this (never the bytes) goes in the database. */
public record StoredFile(String storageKey, String originalName, String contentType, long sizeBytes) {
}
