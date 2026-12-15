package br.com.fatesg.sa3;
public final class TokenIssuer {
    public static void main(String[] args) {
        if (args.length < 2) {
            System.err.println("Uso: TokenIssuer <usuario> <DEVELOPER|SRE|ADMIN> [validade-segundos]");
            System.exit(2);
        }
        long ttl = args.length > 2 ? Long.parseLong(args[2]) : 3600;
        String secret = System.getenv("JWT_SECRET");
        if (secret == null || secret.isBlank()) throw new IllegalStateException("Defina JWT_SECRET");
        System.out.println(new JwtService(secret).issue(args[0], Role.fromClaim(args[1]), ttl));
    }
}