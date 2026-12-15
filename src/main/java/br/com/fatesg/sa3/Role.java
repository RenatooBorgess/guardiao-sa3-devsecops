package br.com.fatesg.sa3;
public enum Role {
    DEVELOPER, SRE, ADMIN;
    public static Role fromClaim(String value) {
        try { return Role.valueOf(value.toUpperCase()); }
        catch (Exception e) { throw new IllegalArgumentException("Papel ausente ou inválido"); }
    }
}