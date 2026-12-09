# Ловец юза (Android)

[![Скачать APK](https://img.shields.io/badge/%E2%AC%87%20%D0%A1%D0%BA%D0%B0%D1%87%D0%B0%D1%82%D1%8C%20APK-ff4d84?style=for-the-badge)](https://github.com/caxaroktoop/Jjhbap/releases/latest/download/LovecYuza.apk)

Кнопка выше скачивает последнюю собранную версию сразу на телефон. Если пишет «Not Found», сборка ещё не закончилась: загляни во вкладку Actions и подожди несколько минут.

Приложение подбирает юзернеймы для TikTok из твоих любимых слов.

## Как получить APK

1. Установи Android Studio: https://developer.android.com/studio
2. Распакуй архив, в Android Studio выбери File > Open и укажи папку LovecYuza.
3. Подожди, пока закончится Gradle Sync (нужен интернет, первый раз 3-10 минут).
4. Меню Build > Build Bundle(s) / APK(s) > Build APK(s).
5. Когда появится уведомление, нажми locate. Файл лежит в app/build/outputs/apk/debug/app-debug.apk.
6. Перекинь app-debug.apk на телефон и открой. Android попросит разрешить установку из неизвестных источников.

Можно сразу запустить на телефоне: включи на нём отладку по USB, подключи кабель и нажми зелёную кнопку Run.

## Где что лежит

- app/src/main/assets/index.html: сам интерфейс приложения (его можно править).
- app/src/main/java/app/lovecyuza/MainActivity.java: окно WebView, открывает ссылки TikTok во внешнем браузере или приложении.
- app/src/main/res: иконка, название и цвета.

Список слов и отметки «свободен / занят» хранятся на телефоне.

## Сборка APK через GitHub (без Android Studio)

1. Создай репозиторий на github.com (New repository).
2. Загрузи в него всё содержимое папки LovecYuza вместе с папкой .github (Add file > Upload files).
3. Открой вкладку Actions. Сборка Build APK запустится сама, а если нет, нажми Run workflow.
4. Через 3-6 минут открой завершённый запуск, внизу в разделе Artifacts скачай LovecYuza-apk. Внутри лежит app-debug.apk.
