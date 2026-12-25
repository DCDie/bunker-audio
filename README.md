<p align="center"><img src="docs/banner.png" alt="Бункер: озвучка катастроф для Android"></p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-5.0%2B-F5D90A?style=flat-square&logo=android&logoColor=F5D90A&labelColor=0D0D0D" alt="Android 5.0+">
  <img src="https://img.shields.io/badge/Java-без_библиотек-F5D90A?style=flat-square&labelColor=0D0D0D" alt="Java без библиотек">
  <img src="https://img.shields.io/badge/Gradle-не_нужен-F5D90A?style=flat-square&labelColor=0D0D0D" alt="Gradle не нужен">
</p>

Помощник ведущего для настольной игры «Бункер». Нажмите на катастрофу: откроется карточка с иллюстрацией и текстом, и сразу зазвучит озвучка.

> [!IMPORTANT]
> Это неофициальный фанатский проект, не связанный с авторами и издателем игры. Озвучки и оригинальных текстов карточек здесь нет: права на них принадлежат правообладателям. В репозитории лежат код, свои иллюстрации и свои короткие описания.

<p align="center">
  <img src="docs/list.webp" width="260" alt="Список катастроф">
  <img src="docs/card.webp" width="260" alt="Карточка катастрофы с плеером">
  <img src="docs/player.webp" width="260" alt="Список с играющим треком">
</p>

## Возможности

- **Одно нажатие**: карточка открывается, озвучка включается.
- **Плеер всегда под рукой**: пауза, перемотка и время видны и в списке, и в карточке.
- **Крупный текст**: удобно читать вслух за столом.
- **Без интернета и разрешений**: всё хранится внутри приложения.
- **Не прерывается**: экран не гаснет во время озвучки, поворот не сбивает воспроизведение.

## Катастрофы

<table align="center">
<tr><td align="center"><img src="res/drawable-nodpi/thumb_001.webp" width="120" alt=""><br><sub><b>01</b> Ядерная война</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_002.webp" width="120" alt=""><br><sub><b>02</b> Химическая война</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_003.webp" width="120" alt=""><br><sub><b>03</b> Метеорит</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_004.webp" width="120" alt=""><br><sub><b>04</b> ГМО-мутанты</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_005.webp" width="120" alt=""><br><sub><b>05</b> Динозавры</sub></td></tr>
<tr><td align="center"><img src="res/drawable-nodpi/thumb_006.webp" width="120" alt=""><br><sub><b>06</b> Супервулканы</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_007.webp" width="120" alt=""><br><sub><b>07</b> Пандемия</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_008.webp" width="120" alt=""><br><sub><b>08</b> Всемирный потоп</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_009.webp" width="120" alt=""><br><sub><b>09</b> Восстание роботов</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_010.webp" width="120" alt=""><br><sub><b>10</b> Власть алгоритмов</sub></td></tr>
<tr><td align="center"><img src="res/drawable-nodpi/thumb_011.webp" width="120" alt=""><br><sub><b>11</b> Информационная война</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_012.webp" width="120" alt=""><br><sub><b>12</b> Зомби-апокалипсис</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_013.webp" width="120" alt=""><br><sub><b>13</b> Потеря эстетики</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_014.webp" width="120" alt=""><br><sub><b>14</b> Страдающий Коля</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_015.webp" width="120" alt=""><br><sub><b>15</b> Зелёный эффект</sub></td></tr>
<tr><td align="center"><img src="res/drawable-nodpi/thumb_016.webp" width="120" alt=""><br><sub><b>16</b> Котапокалипсис</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_017.webp" width="120" alt=""><br><sub><b>17</b> Инопланетяне</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_018.webp" width="120" alt=""><br><sub><b>18</b> Духи и призраки</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_019.webp" width="120" alt=""><br><sub><b>19</b> Русский эпос</sub></td><td align="center"><img src="res/drawable-nodpi/thumb_020.webp" width="120" alt=""><br><sub><b>20</b> Ктулху</sub></td></tr>
</table>

## Сборка

Нужны JDK и Android SDK (`build-tools` 34.0.0, `platforms` android-34) в `~/Library/Android/sdk`. Для другого пути поправьте `BT` и `JAR` в начале [`build.sh`](build.sh).

```bash
git clone https://github.com/DCDie/bunker-audio.git
cd bunker-audio
./build.sh
adb install -r BunkerAudio.apk
```

Без аудио приложение соберётся и покажет карточки, но вместо озвучки сообщит, что запись не удалось воспроизвести.

### Своя озвучка и тексты

| Что | Куда положить |
| --- | --- |
| Аудио | `res/raw/dis_001.mp3` … `dis_020.mp3`, по номеру катастрофы |
| Тексты | `res/values/card_texts.xml`, 20 строк по порядку. При первой сборке создаётся из [`card_texts.sample.xml`](card_texts.sample.xml) |

Оба пути указаны в `.gitignore`, поэтому ваши файлы случайно не попадут в коммит.

## Устройство проекта

| Путь | Что внутри |
| --- | --- |
| [`src/MainActivity.java`](src/MainActivity.java) | Всё приложение: список, карточка, плеер |
| [`res/`](res) | Разметка, цвета, иконки |
| [`art/draw.py`](art/draw.py) | Рисует все 20 иллюстраций кодом на Python |
| [`art/export.sh`](art/export.sh) | Экспортирует их в WebP (нужны `rsvg-convert` и ImageMagick) |
| [`build.sh`](build.sh) | Собирает и подписывает APK |
