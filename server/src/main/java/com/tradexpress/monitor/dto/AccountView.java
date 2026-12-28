package com.tradexpress.monitor.dto;

/**
 * Who is signed in.
 *
 * @param needsAdmin true while no account exists; then there is no name, email and role
 */
public record AccountView(boolean needsAdmin, String name, String email, String role) {}
