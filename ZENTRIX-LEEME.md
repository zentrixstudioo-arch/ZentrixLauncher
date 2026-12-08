# Zentrix Launcher (basado en PojavLauncher, LGPL-3.0)

Cambios hechos sobre PojavLauncher:
- Nombre "Zentrix Launcher", logo Z y nuevo id de paquete `net.zentrix.launcher` (se instala junto al Pojav original).
- Ajustes > Controles > Ratón virtual: **Puntero de mouse personalizado** (eliges cualquier imagen) y **Restaurar puntero**.
- Las cuentas Microsoft muestran el logo de Microsoft en la lista y en el botón de iniciar sesión.
- **Versiones con su propia carpeta:** cada versión nueva (vanilla o Fabric/Quilt) se crea en `games/ZentrixLauncher/instancias/<nombre>/` con sus `mods`, `resourcepacks`, `shaderpacks`, `saves` y `config`. Así no se mezclan mods ni texturas al cambiar de versión.
- Al editar una versión, el botón **Archivos** abre un gestor: eliges Mods / Resource packs / Shaders / Mundos / Config, agregas archivos desde tu teléfono y borras manteniendo pulsado.
- Workflow de GitHub Actions que compila el APK.

## Cómo sacar el .apk (gratis, desde el celular o PC)
1. Crea una cuenta en github.com y un repositorio nuevo (privado o público).
2. Sube TODO el contenido de esta carpeta (incluida `.github`).
3. Pestaña **Actions** > "Zentrix Launcher APK" > **Run workflow**.
4. Espera 15-30 min. Entra a la ejecución terminada y abajo, en **Artifacts**, descarga `ZentrixLauncher-APK` (es un .zip con el .apk dentro).
5. Extrae el zip, abre el .apk en el celular y acepta "instalar apps desconocidas".

Si no sale el artefacto o falla un paso, pega el texto del error.

## Licencia
LGPL-3.0: mantén el código abierto, deja los créditos a PojavLauncher y no uses su nombre ni logo.
