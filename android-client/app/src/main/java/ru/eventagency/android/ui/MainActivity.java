package ru.eventagency.android.ui;
import android.app.*;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.*;
import java.util.*;

import java.util.concurrent.*;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.*;

import ru.eventagency.android.net.*;
import ru.eventagency.android.security.TokenStore;
public class MainActivity extends AppCompatActivity {

    private TokenStore tokens;

    private Api api;

    private ExecutorService io = Executors.newSingleThreadExecutor();

    private LinearLayout root;

    private String userName = "", userId = "";

    private Set<String> roles = new HashSet<>();

    private int page = 0, adminPage = 0;

    private String query = "", auditQuery = "", eventStatusFilter = "";

    private Boolean archivedFilter = false, paidFilter = null;

    private TextView eventsPageLabel;

    private Button previousEventPage, nextEventPage;

    private ArrayList<JsonObject> rows = new ArrayList<>();

    private ArrayList<String> selected = new ArrayList<>();

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        tokens = new TokenStore(this);
        api = ApiClient.get(tokens);
        if (tokens.refresh() != null) {
            tokens.accessToken = null;
            run(api.refresh(Map.of("refreshToken", tokens.refresh())), d -> {
                saveTokens(d);
                loadHome();
            }, e -> login());
        } else login();
    }

    private void setup(String title) {
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(22, 18, 22, 18);
        root.setBackgroundColor(0xfff7f5fc);
        setContentView(root);
        TextView h = new TextView(this);
        h.setText(title);
        h.setTextSize(25);
        h.setTextColor(0xff30266d);
        h.setPadding(0, 4, 0, 14);
        root.addView(h);
    }

    private Button button(String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        root.addView(b);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private EditText field(String hint, int type) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setInputType(type);
        root.addView(e);
        return e;
    }

    private void login() {
        setup("Event Agency");
        TextView sub = new TextView(this);
        sub.setText("Система управления мероприятиями");
        root.addView(sub);
        EditText email = field("Email", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText pass = field("Пароль", InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        TextView msg = new TextView(this);
        root.addView(msg);
        button("Войти", () -> {
            String em = email.getText().toString().trim(), pw = pass.getText().toString();
            if (em.isEmpty() || pw.isEmpty()) {
                msg.setText("Введите email и пароль");
                return;
            }
            Map<String, Object> body = new HashMap<>();
            body.put("email", em);
            body.put("password", pw);
            body.put("clientType", "NATIVE");
            run(api.login(body), d -> {
                saveTokens(d);
                loadHome();
            }, e -> msg.setText("Не удалось войти: " + e));
        });
    }

    private void saveTokens(JsonObject d) {
        tokens.accessToken = d.get("accessToken").getAsString();
        tokens.saveRefresh(d.get("refreshToken").getAsString());
    }

    private void loadHome() {
        run(api.me(), me -> {
            userName = me.get("name").getAsString();
            userId = me.get("id").getAsString();
            roles = new HashSet<>();
            if (me.has("roles"))for (JsonElement r:me.getAsJsonArray("roles"))roles.add(r.getAsString());
            if (me.has("temporaryPassword") && me.get("temporaryPassword").getAsBoolean()) {
                changePassword(true);
                return;
            }
            home();
        }, e -> {
            tokens.clear();
            login();
        });
    }

    private boolean editor() {
        return roles.contains("ROLE_ADMIN") || roles.contains("ROLE_EDITOR");
    }

    private boolean admin() {
        return roles.contains("ROLE_ADMIN");
    }

    private void home() {
        setup("События и клиенты");
        TextView welcome = new TextView(this);
        welcome.setText("Здравствуйте, " + userName + "\nРоль: " + String.join(", ", roles));
        welcome.setTextSize(16);
        root.addView(welcome);
        button("Аналитика", this::analytics);
        button("Мероприятия", () -> {
            page = 0;
            query = "";
            listEvents();
        });
        button("Типы мероприятий", this::references);
        if (admin()) {
            button("Пользователи", () -> adminList(false));
            button("Журнал аудита", () -> adminList(true));
        }
        button("Сменить пароль", () -> changePassword(false));
        button("Выйти", this::logout);
    }

    private void listEvents() {
        setup("Мероприятия");
        TextView account = new TextView(this);
        account.setText("Вы вошли как " + userName);
        root.addView(account);
        button("← Главное меню", this::home);
        button("Выйти из аккаунта", this::logout);
        EditText search = field("Поиск по названию или коду", InputType.TYPE_CLASS_TEXT);
        search.setText(query);
        button("Найти", () -> {
            query = search.getText().toString();
            page = 0;
            fetchEvents();
        });
        button("Фильтры", this::eventFilters);
        if (editor()) {
            button("＋ Новое мероприятие", () -> editEvent(null));
            button("Массовая операция (выбранные)", this::bulkMenu);
            button("Импорт CSV", () -> pickCsv());
            button("Экспорт CSV", this::exportCsv);
        }
        eventsPageLabel = new TextView(this);
        root.addView(eventsPageLabel);
        SwipeRefreshLayout swipe = new SwipeRefreshLayout(this);
        RecyclerView rv = new RecyclerView(this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        swipe.addView(rv);
        root.addView(swipe, new LinearLayout.LayoutParams(-1, 0, 1));
        swipe.setOnRefreshListener(() -> fetchEventsInto(rv, swipe));
        nextEventPage = button("Следующая страница →", () -> {
            page++;
            fetchEvents();
        });
        previousEventPage = button("← Предыдущая страница", () -> {
            if (page>0)page--;
            fetchEvents();
        });
        previousEventPage.setEnabled(page>0);
        fetchEventsInto(rv, swipe);
    }

    private void eventFilters() {
        run(api.statuses(), statuses -> {
            List<String> names = new ArrayList<>(), codes = new ArrayList<>();
            names.add("Любой статус");
            codes.add("");
            for (JsonObject status:statuses)if (bool(status, "active")) {
                names.add(str(status, "name"));
                codes.add(str(status, "code"));
            }
            Spinner statusSpinner = new Spinner(this);
            statusSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
            int selectedStatus = codes.indexOf(eventStatusFilter);
            statusSpinner.setSelection(Math.max(0, selectedStatus));
            RadioGroup archiveGroup = new RadioGroup(this);
            archiveGroup.setOrientation(RadioGroup.VERTICAL);
            String[] archiveLabels = {
                "Все записи", "Только активные", "Только архивные"
            };
            for (int i = 0;i<archiveLabels.length;i++) {
                RadioButton option = new RadioButton(this);
                option.setText(archiveLabels[i]);
                option.setId(i + 1);
                archiveGroup.addView(option);
            }
            archiveGroup.check(archivedFilter == null ? 1:archivedFilter ? 3:2);
            RadioGroup paidGroup = new RadioGroup(this);
            paidGroup.setOrientation(RadioGroup.VERTICAL);
            String[] paidLabels = {
                "Любая оплата", "Оплачено", "Не оплачено"
            };
            for (int i = 0;i<paidLabels.length;i++) {
                RadioButton option = new RadioButton(this);
                option.setText(paidLabels[i]);
                option.setId(i + 11);
                paidGroup.addView(option);
            }
            paidGroup.check(paidFilter == null ? 11:paidFilter ? 12:13);
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(1);
            TextView statusLabel = new TextView(this);
            statusLabel.setText("Статус");
            box.addView(statusLabel);
            box.addView(statusSpinner);
            TextView archiveLabel = new TextView(this);
            archiveLabel.setText("Архив");
            box.addView(archiveLabel);
            box.addView(archiveGroup);
            TextView paidLabel = new TextView(this);
            paidLabel.setText("Оплата");
            box.addView(paidLabel);
            box.addView(paidGroup);
            new AlertDialog.Builder(this).setTitle("Фильтры мероприятий").setView(box)
                .setPositiveButton("Применить", (d, w) -> {
                eventStatusFilter = codes.get(statusSpinner.getSelectedItemPosition());
                int archive = archiveGroup.getCheckedRadioButtonId();
                archivedFilter = archive == 1 ? null:archive == 2 ? false:true;
                int paid = paidGroup.getCheckedRadioButtonId();
                paidFilter = paid == 11 ? null:paid == 12 ? true:false;
                page = 0;
                listEvents();
            }).setNegativeButton("Отмена", null).show();
        }, this::toast);
    }

    private void fetchEvents() {
        listEvents();
    }

    private void fetchEventsInto(RecyclerView rv, SwipeRefreshLayout swipe) {
        run(api.items(query.isEmpty() ? null:query, page, 20, archivedFilter, eventStatusFilter
            .isEmpty() ? null:eventStatusFilter, paidFilter), d -> {
            swipe.setRefreshing(false);
            int totalPages = Math.max(1, d.has("totalPages") ? d.get("totalPages").getAsInt():1);
            if (eventsPageLabel != null)eventsPageLabel.setText("Страница " + (page + 1) + " из " + totalPages);
            if (nextEventPage != null)nextEventPage.setEnabled(page + 1<totalPages);
            if (previousEventPage != null)previousEventPage.setEnabled(page>0);
            JsonArray a = d.has("content") ? d.getAsJsonArray("content"):new JsonArray();
            rows.clear();
            for (JsonElement x:a)rows.add(x.getAsJsonObject());
            rv.setAdapter(new RecyclerView.Adapter<Row>() {
                public Row onCreateViewHolder(android.view.ViewGroup p, int t) {
                    TextView v = new TextView(MainActivity.this);
                    v.setPadding(18, 18, 12, 18);
                    v.setTextSize(16);
                    return new Row(v);
                }
                public void onBindViewHolder(Row h, int i) {
                    JsonObject x = rows.get(i);
                    String id = str(x, "id");
                    String title = str(x, "title");
                    String date = str(x, "eventDate");
                    String budget = str(x, "budget");
                    String status = str(x, "eventStatus");
                    String payment = bool(x, "paid") ? "Оплачено" : "Не оплачено";
                    h.text.setText(title + "\n" + date + " · " + budget + " ₽\n" + status + " · " + payment);
                    h.text.setOnClickListener(v -> detail(x));
                    h.text.setOnLongClickListener(v -> {
                        if (selected.contains(id))selected.remove(id);
                        else selected.add(id);
                        h.text.setBackgroundColor(selected.contains(id) ? 0xffded8fa:0x00000000);
                        return true;
                    });
                }
                public int getItemCount() {
                    return rows.size();
                }
            });
        }, e -> {
            swipe.setRefreshing(false);
            toast(e);
        });
    }

    static class Row extends RecyclerView.ViewHolder {
        TextView text;
        Row(TextView v) {
            super(v);
            text = v;
        }
    }

    private void detail(JsonObject item) {
        String id = str(item, "id");
        setup(str(item, "title"));
        TextView t = new TextView(this);
        String details = "Код: " + str(item, "externalCode") + "\nДата: " + str(item,
            "eventDate") + "\nТип: " + str(item, "eventType") + "\nСтатус: " + str(item,
                "eventStatus") + "\nБюджет: " + str(item, "budget") + " ₽" + "\nГостей: "
                    + str(item, "guestCount") + "\nОплачено: " + bool(item, "paid")
                        + "\nПриоритет: " + str(item, "priority") + "\nТеги: " + str(item,
                            "tags") + "\nОписание: " + str(item, "description");
        t.setText(details);
        root.addView(t);
        if (editor()) {
            button("Изменить", () -> editEvent(item));
            button(bool(item, "archived") ? "Восстановить":"В архив", () -> run(bool(item,
                "archived") ? api.restore(id):api.archive(id), d -> {
                toast("Готово");
                listEvents();
            }, this::toast));
            if (admin() && bool(item, "archived")) {
                button("Удалить окончательно", () -> new AlertDialog.Builder(this)
                    .setMessage("Удалить навсегда?") .setPositiveButton("Удалить",
                        (a, b) -> run(api.delete(id), this::listEvents, this::toast))
                            .setNegativeButton("Отмена", null) .show());
            }
        }
        button("Заметки", () -> notes(id));
        button("← К списку", this::listEvents);
    }

    private void editEvent(JsonObject old) {
        run(api.references(), types -> run(api.statuses(), statuses -> run(api.clients(),
            clients -> showEventForm(old, types, statuses, clients), this::toast), this::toast), this::toast);
    }

    private void showEventForm(JsonObject old, List<JsonObject> types, List<JsonObject> statuses,
        List<JsonObject> clients) {
        setup(old == null ? "Новое мероприятие":"Изменение мероприятия");
        EditText code = field("Внешний код", 1);
        EditText title = field("Название", 1);
        EditText date = field("Дата YYYY-MM-DD", 1);
        EditText budget = field("Бюджет", 8194);
        EditText guests = field("Количество гостей", 2);
        EditText description = field("Описание", 1);
        EditText tags = field("Теги через запятую", 1);
        Spinner client = spinner(clients, "Выберите клиента", "name", "id");
        Spinner type = spinner(active(types), "Выберите тип", "name", "code");
        Spinner status = spinner(active(statuses), "Выберите статус", "name", "code");
        CheckBox paid = new CheckBox(this);
        paid.setText("Оплачено");
        root.addView(paid);
        if (old != null) {
            put(code, old, "externalCode");
            put(title, old, "title");
            put(date, old, "eventDate");
            put(budget, old, "budget");
            put(guests, old, "guestCount");
            paid.setChecked(bool(old, "paid"));
            put(description, old, "description");
            put(tags, old, "tags");
            selectSpinner(client, clients, str(old, "clientId"), "id");
            selectSpinner(type, active(types), str(old, "eventType"), "code");
            selectSpinner(status, active(statuses), str(old, "eventStatus"), "code");
        }
        button("Сохранить", () -> {
            try {
                if (title.getText().toString().trim().isEmpty() || code.getText()
                    .toString().trim().isEmpty())throw new IllegalArgumentException();
                JsonObject obj = new JsonObject();
                obj.addProperty("externalCode", code.getText().toString().trim());
                obj.addProperty("clientId", Long.parseLong(selectedValue(client, clients, "id")));
                obj.addProperty("eventType", selectedValue(type, active(types), "code"));
                obj.addProperty("eventStatus", selectedValue(status, active(statuses), "code"));
                obj.addProperty("title", title.getText().toString().trim());
                obj.addProperty("eventDate", date.getText().toString().trim());
                obj.addProperty("budget", new java.math.BigDecimal(budget.getText().toString().trim()));
                obj.addProperty("guestCount", Integer.parseInt(guests.getText().toString().trim()));
                obj.addProperty("paid", paid.isChecked());
                obj.addProperty("description", description.getText().toString());
                if (old != null && old.has("version")) {
                    obj.addProperty("version", old.get("version").getAsLong());
                }
                JsonArray ta = new JsonArray();
                for (String x:tags.getText().toString().split(","))if (!x.trim().isEmpty())ta.add(x.trim());
                obj.add("tags", ta);
                run(old == null ? api.createItem(obj) : api.updateItem(str(old, "id"), obj), d -> {
                    toast("Сохранено");
                    listEvents();
                }, this::toast);
            } catch (Exception e) {
                toast("Заполните обязательные поля и проверьте дату и числа");
            }
        });
        button("Отмена", this::listEvents);
    }

    private List<JsonObject> active(List<JsonObject> items) {
        List<JsonObject> result = new ArrayList<>();
        for (JsonObject item:items)if (bool(item, "active"))result.add(item);
        return result;
    }

    private Spinner spinner(List<JsonObject> items, String hint, String labelKey, String valueKey) {
        List<String> labels = new ArrayList<>();
        labels.add(hint);
        for (JsonObject item:items)labels.add(str(item, labelKey));
        Spinner spinner = new Spinner(this);
        spinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels));
        root.addView(spinner);
        return spinner;
    }

    private void selectSpinner(Spinner spinner, List<JsonObject> items, String selected, String key) {
        for (int i = 0;i<items.size();i++)if (str(items.get(i), key).equals(selected)) {
            spinner.setSelection(i + 1);
            return;
        }
    }

    private String selectedValue(Spinner spinner, List<JsonObject> items, String key) {
        int index = spinner.getSelectedItemPosition()-1;
        if (index<0 || index >= items.size())throw new IllegalArgumentException();
        return str(items.get(index), key);
    }

    private void notes(String id) {
        run(api.notes(id), a -> {
            setup("Заметки к мероприятию");
            for (JsonObject n:a) {
                TextView t = new TextView(this);
                t.setPadding(8, 12, 8, 12);
                String pinLabel = bool(n, "pinned") ? " · Закреплена" : "";
                t.setText(str(n, "content") + "\n" + str(n, "author") + " · " + str(n, "createdAt") + pinLabel);
                root.addView(t);
                if (editor()) {
                    button("Изменить / закрепить", () -> noteDialog(id, n));
                    button("Удалить заметку", () -> new AlertDialog.Builder(this)
                        .setMessage("Удалить эту заметку?") .setPositiveButton("Удалить",
                            (d, w) -> run(api.deleteNote(id, str(n, "id")), () -> notes(id),
                                this::toast)) .setNegativeButton("Отмена", null) .show());
                }
            }
            if (editor())button("＋ Добавить заметку", () -> noteDialog(id, null));
            button("←", () -> listEvents());
        }, this::toast);
    }

    private void noteDialog(String eventId, JsonObject note) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        EditText input = new EditText(this);
        input.setHint("Текст заметки");
        input.setMinLines(3);
        CheckBox pinned = new CheckBox(this);
        pinned.setText("Закрепить заметку");
        if (note != null) {
            input.setText(str(note, "content"));
            pinned.setChecked(bool(note, "pinned"));
        }
        box.addView(input);
        box.addView(pinned);
        new AlertDialog.Builder(this).setTitle(note == null ? "Новая заметка":"Изменить заметку")
            .setView(box).setPositiveButton("Сохранить", (d, w) -> {
            String content = input.getText().toString().trim();
            if (content.isEmpty()) {
                toast("Введите текст заметки");
                return;
            }
            Map<String, Object> body = Map.of("content", content, "pinned", pinned.isChecked());
            Call<JsonObject> call = note == null ? api.addNote(eventId, body):api
                .updateNote(eventId, str(note, "id"), body);
            run(call, x -> notes(eventId), this::toast);
        }).setNegativeButton("Отмена", null).show();
    }

    private void analytics() {
        run(api.analytics(), d -> {
            setup("Аналитика");
            TextView t = new TextView(this);
            t.setText("Всего мероприятий: " + str(d, "total") + "\nАктивных: " + str(d,
                "active") + "\nВ архиве: " + str(d, "archived") + "\nОплачено: "
                    + str(d, "paid") + "\nСредний бюджет: " + str(d, "averageBudget")
                        + " ₽" + "\n\nПо типам: " + str(d, "byType") + "\nПо статусам: "
                            + str(d, "byStatus") + "\nПо приоритету: " + str(d, "byPriority"));
            root.addView(t);
            button("←", this::home);
        }, this::toast);
    }

    private void references() {
        run(api.references(), a -> {
            setup("Типы мероприятий");
            for (JsonObject x:a) {
                TextView t = new TextView(this);
                t.setText(str(x, "name") + " (" + str(x, "code") + ") · " + (bool(x, "active") ? "активен":"отключен"));
                root.addView(t);
                if (admin())button("Изменить " + str(x, "code"), () -> refDialog(x));
            }
            if (admin())button("＋ Добавить тип", () -> refDialog(null));
            button("←", this::home);
        }, this::toast);
    }

    private void refDialog(JsonObject old) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        EditText code = new EditText(this), name = new EditText(this);
        CheckBox active = new CheckBox(this);
        code.setHint("Код");
        name.setHint("Название");
        active.setText("Тип активен");
        active.setChecked(old == null || bool(old, "active"));
        box.addView(code);
        box.addView(name);
        box.addView(active);
        if (old != null) {
            code.setText(str(old, "code"));
            name.setText(str(old, "name"));
        }
        new AlertDialog.Builder(this).setTitle("Тип мероприятия").setView(box).setPositiveButton("Сохранить",
            (d, w) -> {
            Map<String, Object> body = Map.of("code", code.getText().toString().trim(),
                "name", name.getText().toString().trim(), "active", active.isChecked());
            run(old == null ? api.createReference(body):api.updateReference(str(old,
                "id"), body), x -> references(), this::toast);
        }).setNegativeButton("Отмена", null).show();
    }

    private void adminList(boolean audit) {
        if (!audit)adminPage = 0;
        showAdminList(audit);
    }

    private void showAdminList(boolean audit) {
        Call<JsonObject> request = audit ? api.audit(auditQuery.isEmpty() ? null:auditQuery,
            adminPage):api.users(adminPage, 20);
        run(request, d -> {
            setup(audit ? "Журнал аудита":"Пользователи");
            if (audit) {
                EditText search = field("Поиск по событиям", 1);
                search.setText(auditQuery);
                button("Найти", () -> {
                    auditQuery = search.getText().toString().trim();
                    adminPage = 0;
                    showAdminList(true);
                });
            }
            JsonArray items = d.has("content") ? d.getAsJsonArray("content"):new JsonArray();
            for (JsonElement item:items) {
                JsonObject row = item.getAsJsonObject();
                TextView text = new TextView(this);
                text.setPadding(8, 10, 8, 10);
                if (audit) {
                    text.setText(str(row, "createdAt") + " · " + str(row, "eventType")
                        + "\n" + str(row, "description"));
                } else {
                    String state = bool(row, "active") ? "Активен" : "Отключен";
                    text.setText(str(row, "name") + " · " + str(row, "email") + "\n"
                        + str(row, "roles") + " · " + state);
                }
                root.addView(text);
                if (!audit) {
                    button("Изменить пользователя", () -> editUser(row));
                    button("Сбросить временный пароль", () -> run( api.resetPassword(str(row,
                        "id")), result -> new AlertDialog.Builder(this) .setMessage("Временный пароль: "
                            + str(result, "temporaryPassword")) .setPositiveButton("OK", null) .show(), this::toast));
                }
            }
            int totalPages = d.has("totalPages") ? d.get("totalPages").getAsInt():1;
            TextView pageLabel = new TextView(this);
            pageLabel.setText("Страница " + (adminPage + 1) + " из " + Math.max(1, totalPages));
            root.addView(pageLabel);
            if (adminPage>0)button("← Предыдущая страница", () -> {
                adminPage--;
                showAdminList(audit);
            });
            if (adminPage + 1<totalPages)button("Следующая страница →", () -> {
                adminPage++;
                showAdminList(audit);
            });
            if (!audit && admin())button("＋ Создать пользователя", this::createUser);
            button("←", this::home);
        }, this::toast);
    }

    private void editUser(JsonObject x) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        EditText email = new EditText(this), name = new EditText(this), role = new EditText(this);
        CheckBox active = new CheckBox(this);
        email.setHint("Email");
        name.setHint("Имя");
        role.setHint("Роль");
        email.setText(str(x, "email"));
        name.setText(str(x, "name"));
        String current = "ROLE_VIEWER";
        try {
            JsonArray rs = x.getAsJsonArray("roles");
            if (rs.size()>0)current = rs.get(0).getAsString();
        } catch (Exception ignored) {
        }
        role.setText(current);
        active.setText("Учётная запись активна");
        active.setChecked(bool(x, "active"));
        box.addView(email);
        box.addView(name);
        box.addView(role);
        box.addView(active);
        new AlertDialog.Builder(this).setTitle("Управление пользователем").setView(box)
            .setPositiveButton("Сохранить", (d, w) -> {
            Map<String, Object> body = new HashMap<>();
            body.put("email", email.getText().toString().trim());
            body.put("name", name.getText().toString().trim());
            body.put("roles", List.of(role.getText().toString().trim()));
            body.put("active", active.isChecked());
            run(api.updateUser(str(x, "id"), body), r -> adminList(false), this::toast);
        }).setNegativeButton("Отмена", null).show();
    }

    private void createUser() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        EditText email = new EditText(this), name = new EditText(this), password = new EditText(this),
            role = new EditText(this);
        email.setHint("Email");
        name.setHint("Имя");
        password.setHint("Пароль (12+ символов)");
        role.setHint("Роль: ROLE_VIEWER / ROLE_EDITOR / ROLE_ADMIN");
        box.addView(email);
        box.addView(name);
        box.addView(password);
        box.addView(role);
        new AlertDialog.Builder(this).setTitle("Новый пользователь").setView(box)
            .setPositiveButton("Создать", (d, w) -> {
            Map<String, Object> body = new HashMap<>();
            body.put("email", email.getText().toString());
            body.put("name", name.getText().toString());
            body.put("password", password.getText().toString());
            body.put("roles", List.of(role.getText().toString().trim().isEmpty() ? "ROLE_VIEWER":role
                .getText().toString()));
            body.put("active", true);
            run(api.createUser(body), x -> adminList(false), this::toast);
        }).setNegativeButton("Отмена", null).show();
    }

    private void changePassword(boolean force) {
        setup(force ? "Смените временный пароль":"Смена пароля");
        EditText old = field("Текущий пароль", 129), n = field("Новый пароль (не менее 12 символов)",
            129), confirm = field("Повторите новый пароль", 129);
        button("Сохранить", () -> {
            if (n.length()<12 || !n.getText().toString().equals(confirm.getText().toString())) {
                toast("Пароли не совпадают или короче 12 символов");
                return;
            }
            run(api.password(Map.of("oldPassword", old.getText().toString(), "newPassword",
                n.getText().toString())), () -> {
                tokens.clear();
                toast("Пароль изменен, войдите снова");
                login();
            }, this::toast);
        });
        if (!force)button("Отмена", this::home);
    }

    private void bulkMenu() {
        if (selected.isEmpty()) {
            toast("Удерживайте строки, чтобы выбрать записи");
            return;
        }
        String[] actions = {
            "Архивировать",
            "Восстановить",
            "Добавить тег",
            "Удалить тег",
            "Изменить статус"
        };
        new AlertDialog.Builder(this)
                .setTitle("Массовая операция · " + selected.size())
                .setItems(actions, (d, w) -> {
                    String[] codes = {
                        "archive", "restore", "addTag", "removeTag", "setStatus"
                    };
                    if (w == 2 || w == 3) {
                        EditText input = new EditText(this);
                        input.setHint("Тег");
                        new AlertDialog.Builder(this)
                                .setTitle(actions[w])
                                .setView(input)
                                .setPositiveButton("Выполнить", (a, b) ->
                                        bulk(codes[w], null, input.getText().toString()))
                                .setNegativeButton("Отмена", null)
                                .show();
                    } else if (w == 4) {
                        EditText input = new EditText(this);
                        input.setHint("Статус-код");
                        new AlertDialog.Builder(this)
                                .setTitle(actions[w])
                                .setView(input)
                                .setPositiveButton("Выполнить", (a, b) ->
                                        bulk(codes[w], input.getText().toString(), null))
                                .setNegativeButton("Отмена", null)
                                .show();
                    } else {
                        bulk(codes[w], null, null);
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void bulk(String action) {
        bulk(action, null, null);
    }

    private void bulk(String action, String status, String tag) {
        if (selected.isEmpty()) {
            toast("Удерживайте строки, чтобы выбрать записи");
            return;
        }
        run(api.bulk(bulkBody(selected, action, status, tag)), d -> {
            toast("Выполнено: " + str(d, "succeeded") + "; ошибок: " + str(d, "errors"));
            selected.clear();
            listEvents();
        }, this::toast);
    }

    private static Map<String, Object> bulkBody(List<String> ids, String action, String status, String tag) {
        Map<String, Object> m = new HashMap<>();
        m.put("ids", new ArrayList<>(ids));
        m.put("action", action);
        if (status != null)m.put("status", status);
        if (tag != null)m.put("tag", tag);
        return m;
    }

    private void pickCsv() {
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
        i.setType("text/*");
        i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        startActivityForResult(i, 41);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 42 && resultCode == RESULT_OK && data != null) {
            io.execute(() -> {
                try {
                    retrofit2.Response<okhttp3.ResponseBody> response = api.export(query
                        .isEmpty() ? null:query, archivedFilter, eventStatusFilter
                            .isEmpty() ? null:eventStatusFilter, paidFilter).execute();
                    if (!response.isSuccessful() || response.body() == null)throw new Exception("HTTP "
                        + response.code());
                    java.io.OutputStream out = getContentResolver().openOutputStream(data.getData());
                    out.write(response.body().bytes());
                    out.close();
                    runOnUiThread(() -> toast("CSV сохранен"));
                } catch (Exception e) {
                    runOnUiThread(() -> toast("Не удалось экспортировать CSV"));
                }
            });
            return;
        }
        if (requestCode == 41 && resultCode == RESULT_OK && data != null) {
            try {
                java.io.InputStream in = getContentResolver().openInputStream(data.getData());
                java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
                byte[] chunk = new byte[8192];
                int count;
                while ((count = in.read(chunk)) != -1)buffer.write(chunk, 0, count);
                byte[] bytes = buffer.toByteArray();
                in.close();
                RequestBody body = RequestBody.create(bytes, MediaType.parse("text/csv"));
                MultipartBody.Part file = MultipartBody.Part.createFormData("file", "events.csv", body);
                run(api.preview(file, "create"), preview -> {
                    int errors = preview.has("errorRows") ? preview.get("errorRows").getAsInt():1;
                    AlertDialog.Builder dialog = new AlertDialog.Builder(this).setTitle("Проверка CSV")
                        .setMessage("Корректных строк: " + str(preview, "validRows") + "\nОшибок: " + errors);
                    if (errors == 0)dialog.setPositiveButton("Импортировать", (d,
                        w) -> run(api.applyImport(file, "create"), r -> {
                        toast("Импортировано: " + str(r, "appliedRows"));
                        listEvents();
                    }, this::toast));
                    dialog.setNegativeButton("Закрыть", null).show();
                }, this::toast);
            } catch (Exception e) {
                toast("Не удалось прочитать CSV");
            }
        }
    }

    private void exportCsv() {
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);
        i.setType("text/csv");
        i.putExtra(android.content.Intent.EXTRA_TITLE, "events.csv");
        startActivityForResult(i, 42);
    }

    private void logout() {
        String refresh = tokens.refresh();
        if (refresh != null)run(api.logout(Map.of("refreshToken", refresh)), () -> {
            tokens.clear();
            login();
        }, e -> {
            tokens.clear();
            login();
        });
        else {
            tokens.clear();
            login();
        }
    }
    interface Success {
        void accept(JsonObject data);
    }

    private void run(Call<JsonObject> call, Success ok, java.util.function.Consumer<String> fail) {
        io.execute(() -> {
            try {
                Response<JsonObject> r = call.execute();
                if (r.isSuccessful() && r.body() != null)runOnUiThread(() -> ok.accept(r.body()));
                else {
                    String message = "HTTP " + r.code();
                    if (r.errorBody() != null)message = r.errorBody().string();
                    String m = message;
                    runOnUiThread(() -> fail.accept(m));
                }
            } catch (Exception e) {
                runOnUiThread(() -> fail.accept("Нет связи с сервером"));
            }
        });
    }

    private void run(Call<List<JsonObject>> call, java.util.function.Consumer<List<JsonObject>> ok,
        java.util.function.Consumer<String> fail) {
        io.execute(() -> {
            try {
                Response<List<JsonObject>> response = call.execute();
                if (response.isSuccessful() && response.body() != null)runOnUiThread(() -> ok.accept(response.body()));
                else runOnUiThread(() -> fail.accept("HTTP " + response.code()));
            } catch (Exception e) {
                runOnUiThread(() -> fail.accept("Нет связи с сервером"));
            }
        });
    }

    private void run(Call<Void> call, Runnable ok, java.util.function.Consumer<String> fail) {
        io.execute(() -> {
            try {
                Response<Void> r = call.execute();
                runOnUiThread(() -> {
                    if (r.isSuccessful())ok.run();
                    else fail.accept("HTTP " + r.code());
                });
            } catch (Exception e) {
                runOnUiThread(() -> fail.accept("Нет связи с сервером"));
            }
        });
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    private static String str(JsonObject o, String k) {
        try {
            return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).toString().replaceAll("^\"|\"$", ""):"—";
        } catch (Exception e) {
            return "—";
        }
    }

    private static boolean bool(JsonObject o, String k) {
        try {
            return o.has(k) && o.get(k).getAsBoolean();
        } catch (Exception e) {
            return false;
        }
    }

    private static void put(EditText e, JsonObject o, String k) {
        if (o.has(k) && !o.get(k).isJsonNull())e.setText(str(o, k));
    }
}
