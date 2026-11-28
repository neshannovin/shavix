#!/bin/sh
#
# Gradle wrapper start script for POSIX systems.
# (If gradle/wrapper/gradle-wrapper.jar is missing, the GitHub workflow
#  regenerates the official wrapper files automatically.)
#

APP_NAME="Gradle"
APP_BASE_NAME=${0##*/}

# Resolve APP_HOME (directory of this script)
app_path=$0
while [ -h "$app_path" ]; do
    ls=$(ls -ld "$app_path")
    link=${ls#*' -> '}
    case $link in
        /*) app_path=$link ;;
        *) app_path=${app_path%"${app_path##*/}"}$link ;;
    esac
done
APP_HOME=$(cd "${app_path%"${app_path##*/}"}." >/dev/null 2>&1 && pwd -P) || exit

DEFAULT_JVM_OPTS='"-Xmx64m" "-Xms64m"'
CLASSPATH=$APP_HOME/gradle/wrapper/gradle-wrapper.jar

if [ ! -f "$CLASSPATH" ]; then
    echo "ERROR: $CLASSPATH not found." >&2
    exit 1
fi

if [ -n "$JAVA_HOME" ]; then
    JAVACMD=$JAVA_HOME/bin/java
    if [ ! -x "$JAVACMD" ]; then
        echo "ERROR: JAVA_HOME is set to an invalid directory: $JAVA_HOME" >&2
        exit 1
    fi
else
    JAVACMD=java
    command -v java >/dev/null 2>&1 || {
        echo "ERROR: JAVA_HOME is not set and no 'java' command could be found." >&2
        exit 1
    }
fi

eval set -- $DEFAULT_JVM_OPTS $JAVA_OPTS $GRADLE_OPTS \
    "\"-Dorg.gradle.appname=$APP_BASE_NAME\"" \
    -classpath "\"\$CLASSPATH\"" \
    org.gradle.wrapper.GradleWrapperMain '"$@"'

exec "$JAVACMD" "$@"
