# IceAutoMine

Плагин автошахты с редкостями (Обычная, Редкая, Мифическая, Легендарная, Адская, Эндер) для Paper и Folia (Minecraft 1.21+).

## Возможности

- 6 настраиваемых редкостей шахты с весами выпадения и собственным составом руд.
- Автоматический сброс по таймеру и безопасная телепортация игроков наверх перед заполнением.
- Поддержка PlaceholderAPI (`%iceautomine_tier%`, `%iceautomine_next_tier%`, `%iceautomine_time%`, `%iceautomine_time_seconds%`, `%iceautomine_percent%`).
- Полная поддержка Folia (`folia-supported: true`) и горячая перезагрузка без перезапуска сервера.

## Команды

- `/iceautomine reset [редкость]` (`/automine reset`) — принудительно обновить шахту.
- `/iceautomine setpos1` / `/iceautomine setpos2` — задать углы шахты по позиции игрока.
- `/iceautomine status` — показать текущую редкость и таймер.
- `/iceautomine reload` — перезагрузить `config.yml` и `messages.yml`.

## Права

- `iceautomine.admin` — полный доступ к управлению автошахтой.
