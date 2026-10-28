# shell.nix - temporary dev environment for Nachos 5.0j
#
# Put this file in the top-level folder, next to the nachos/ directory.
# Usage:
#   nix-shell                       # enter the environment
#   cd nachos/proj1 && make         # compile
#   java nachos.machine.Machine     # run
#   exit                            # leave (nothing stays installed)

# The whole file is a function. Its argument `pkgs` is the package set.
# `? import <nixpkgs> { }` = default value: use the nixpkgs channel your
# system is subscribed to (nixos-unstable on this laptop).
{ pkgs ? import <nixpkgs> { } }:

# `let ... in` defines local names that are used further down.
let
  # Pin Java 21 instead of the default `pkgs.jdk` (currently 25).
  # JDK 24+ removed SecurityManager completely, and Nachos needs it.
  # jdk17 would also work.
  jdk = pkgs.jdk21;

  # writeShellScriptBin builds a package containing one script, bin/java.
  # Because it is listed before the real JDK in `packages`, typing `java`
  # runs this script instead of the JDK's own java binary.
  javaWrapper = pkgs.writeShellScriptBin "java" ''
    # Send stderr through grep to drop the 4 harmless
    # "setSecurityManager is deprecated" warning lines.
    # Every other error or warning still shows.
    # ${pkgs.gnugrep} is replaced with grep's exact /nix/store path.
    exec 2> >(${pkgs.gnugrep}/bin/grep --line-buffered -v -E \
      '^WARNING: (A terminally deprecated method in java.lang.System|System::setSecurityManager|Please consider reporting this to the maintainers of nachos)' >&2)

    # Start the real Java 21. The flag allows the SecurityManager
    # (Java 18+ refuses it otherwise). "$@" passes on your arguments,
    # e.g. nachos.machine.Machine.
    exec ${jdk}/bin/java -Djava.security.manager=allow "$@"
  '';
in

# mkShell describes the shell that `nix-shell` opens.
pkgs.mkShell {
  # Packages added to PATH inside the shell. Order matters: earlier wins.
  packages = [
    javaWrapper   # our `java` script (must come before jdk)
    jdk           # javac, jar, etc. come from here
    pkgs.gnumake  # `make`, used by the Nachos Makefiles
  ];

  # Any other attribute becomes an environment variable inside the shell.
  # javac reads JDK_JAVAC_OPTIONS automatically, so the Makefiles don't
  # need changes.
  #   --release 8 : compile as Java 8. The old KThread.java calls a bare
  #                 yield(), which Java 14+ rejects otherwise.
  #   -nowarn     : hide the deprecation warnings from the old code.
  JDK_JAVAC_OPTIONS = "--release 8 -nowarn";
}
