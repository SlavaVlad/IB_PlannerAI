# Состояние установки WSL

- WSL 3.0.5 установлен из MSI с проверенной подписью Microsoft; installer exit 0.
- Компоненты WSL и VirtualMachinePlatform включены, компьютер перезагружен пользователем.
- Дистрибутив `OpenJevResearch`: Ubuntu 24.04.5 LTS, WSL2 kernel 6.18.58.1.
- Диск дистрибутива: `F:\Android\WSL\OpenJevResearch`; внутри Linux `/root/openjev-research` для стенда и `/opt/openjev` для инструментов.
- Образ проверен SHA-256: `bb415d824822c4b878125729af451a5d18fb13d1cf5cbed9a7393ad64ac6039e`.
- WSL показывает 15 GiB RAM и 4 GiB swap. Виртуальный размер диска ~1 TiB НЕ равен свободному месту физического F:; контролировать место на Windows.
- `provision_linux.sh` завершён: Bazel 7.6.1, Clang 18.1.3, OpenJDK 17 установлены.
- `provision_ml_android.sh` завершён: Linux NDK r28b (28.1.13356709), uv 0.13.12, Python 3.13.18, venv `/root/openjev-research/.venv`. Контрольные суммы NDK и uv проверены.
- Запущены baseline Android ARM64 build (`baseline_wsl.sh`) и установка CPU-зависимостей Python (`install_reference.sh`); результаты пока ожидаются.
- Телефон в Windows ADB не обнаружен.

Первый импорт не прошёл с ERROR_PATH_NOT_FOUND; после явного создания каталога назначения повторный импорт успешен. Дистрибутивы не удалялись, автоматической перезагрузки нет.

Команда входа:

```powershell
& 'C:\Program Files\WSL\wsl.exe' -d OpenJevResearch -u root
```

Root используется для provisioning в отдельном стенде; запуск модели не требует root и не предоставляет ей доступ к Android actions. Сетевые загрузки нужны для инструментов/весов, не для отправки пользовательских запросов.
