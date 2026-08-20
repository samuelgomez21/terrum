#!/bin/sh
set -eu

WATCH_INTERVAL="${BACKEND_DEV_WATCH_INTERVAL_SECONDS:-4}"
DEBOUNCE_SECONDS="${BACKEND_DEV_DEBOUNCE_SECONDS:-6}"
INITIAL_WATCH_DELAY="${BACKEND_DEV_INITIAL_WATCH_DELAY_SECONDS:-15}"
COMPILE_MARKER="target/.last-dev-compile"
COMPILE_LOCK_DIR="target/.dev-compile.lock"
WATCH_PATHS="src/main"

compile_backend() {
  if ! mkdir "$COMPILE_LOCK_DIR" 2>/dev/null; then
    echo "[dev-watch] Ya hay una compilación del watcher en curso. Se omite este ciclo."
    return 0
  fi

  echo "[dev-watch] Compilando backend..."
  if mvn -B -DskipTests compile; then
    mkdir -p target
    touch "$COMPILE_MARKER"
    echo "[dev-watch] Compilación lista. DevTools reiniciará Spring si hubo cambios de clases o resources."
  else
    echo "[dev-watch] La compilación falló. Corrige el error y guarda de nuevo."
  fi

  rmdir "$COMPILE_LOCK_DIR" 2>/dev/null || true
}

touch_compile_marker() {
  mkdir -p target
  rmdir "$COMPILE_LOCK_DIR" 2>/dev/null || true
  touch "$COMPILE_MARKER"
}

has_backend_changes() {
  if [ ! -f "$COMPILE_MARKER" ]; then
    return 0
  fi

  changed_file="$(find $WATCH_PATHS -type f \( \
    -name "*.java" -o \
    -name "*.properties" -o \
    -name "*.yml" -o \
    -name "*.yaml" -o \
    -name "*.xml" \
  \) -newer "$COMPILE_MARKER" -print -quit)"

  [ -n "$changed_file" ]
}

watch_backend() {
  echo "[dev-watch] Watcher activo: polling cada ${WATCH_INTERVAL}s, debounce de ${DEBOUNCE_SECONDS}s."
  while true; do
    if has_backend_changes; then
      echo "[dev-watch] Cambios detectados. Esperando ${DEBOUNCE_SECONDS}s para agrupar guardados..."
      sleep "$DEBOUNCE_SECONDS"
      if has_backend_changes; then
        compile_backend
      fi
    fi
    sleep "$WATCH_INTERVAL"
  done
}

stop_watch() {
  if [ -n "${WATCH_PID:-}" ]; then
    kill "$WATCH_PID" 2>/dev/null || true
  fi
  if [ -n "${SPRING_PID:-}" ]; then
    kill "$SPRING_PID" 2>/dev/null || true
  fi
}

trap stop_watch INT TERM EXIT

touch_compile_marker

echo "[dev-watch] Iniciando Spring Boot en modo desarrollo. spring-boot:run hará la compilación inicial..."
mvn -B spring-boot:run -Dspring-boot.run.fork=true -Dspring-boot.run.jvmArguments="${SPRING_BOOT_RUN_JVM_ARGUMENTS:-}" &
SPRING_PID="$!"

sleep "$INITIAL_WATCH_DELAY"
watch_backend &
WATCH_PID="$!"

wait "$SPRING_PID"
