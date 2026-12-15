# Публикация Proxy Router

[GitHub Actions](../.github/workflows/build.yml) собирает и тестирует Fabric и NeoForge для каждой версии из [матрицы Gradle](../gradle/minecraft-targets.json) на JDK 25. В разделе **Artifacts** доступны готовые JAR. После успешной проверки тега все JAR прикрепляются к одному [релизу GitHub](https://github.com/novitpw/proxy-router/releases) с описанием из [CHANGELOG.md](../CHANGELOG.md).

| Событие | Результат |
| --- | --- |
| Push в ветку, pull request, ручной запуск **Run workflow** | Сборка, JUnit, проверка JAR и заметок к релизу без публикации |
| Push тега `v0.1.0` при `mod_version=0.1.0` | Те же проверки и обычный релиз GitHub |
| Push тега `v0.2.0-beta.1` или `v0.2.0-alpha.1` | При совпадении с `mod_version` предварительный релиз GitHub (**Pre-release**) |

Для GitHub используется встроенный `GITHUB_TOKEN`. Право `contents: write` получает только задание выпуска. Ограничьте создание тегов `v*` теми, кому доверяете выпуск релизов.

Если при скачивании зависимостей Gradle получает HTTP 429, Actions повторяет сборку через 30 и 90 секунд с зеркалом Maven Central от Google. Для той же проверки локально добавьте `-PuseCentralMirror=true` к команде Gradle.

## Выпуск версии

1. Задайте `mod_version` без префикса `v` в [gradle.properties](../gradle.properties). В [CHANGELOG.md](../CHANGELOG.md) добавьте раздел с заголовком вида `## 0.1.0`. Для первого релиза эти файлы уже заполнены.
2. Закоммитьте изменения и отправьте ветку. Проверьте JAR из **Artifacts** в клиентах Fabric и NeoForge. Убедитесь, что доступны общий прокси и правила серверов, а F3 показывает выбранный маршрут после подключения.
3. На проверенном коммите создайте и отправьте тег. Для версии 0.1.0 выполните

   ```sh
   git tag -a v0.1.0 -m "Proxy Router 0.1.0"
   git push origin v0.1.0
   ```

4. Откройте **Actions → Build and publish** и проверьте шаг **Publish GitHub release**. В разделе **Assets** релиза должны быть два JAR на каждую версию Minecraft.

Если загрузка прервалась, исправьте причину и выберите **Re-run failed jobs** в запуске тега. Скрипт сверит уже загруженные JAR на GitHub побайтово, добавит недостающие и опубликует черновик. При несовпадении публикация остановится. Для изменённых файлов выпустите новую версию с новым тегом.

### Проверка локально без публикации

Из корня проекта в Bash с JDK 25, `jq`, `unzip` и Node.js 22 или новее выполните

```bash
set -e
for mc in $(jq -r 'keys[]' gradle/minecraft-targets.json); do
  ./gradlew build -Pminecraft_version="$mc"
done
node .github/scripts/release.mjs
```

[Скрипт](../.github/scripts/release.mjs) проверяет целостность JAR, версию мода, точную версию Minecraft, метаданные загрузчика, маппинги Fabric, лицензию, значок, конфигурацию миксинов и вложенные библиотеки. В этом режиме токен не нужен.
