import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.system.exitProcess
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

// -------------------- Данные по умолчанию --------------------
val DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy").withLocale(Locale.getDefault())

val PRIORITIES = listOf("Низкий", "Средний", "Высокий", "Срочный")
val PRIORITY_EMOJI = mapOf(
    "Низкий" to "🔵",
    "Средний" to "🟡",
    "Высокий" to "🟠",
    "Срочный" to "🔴"
)
val CATEGORIES = mutableSetOf("Работа", "Личное", "Учеба", "Здоровье", "Финансы")

// ANSI цвета для консоли (можно убрать, если консоль не поддерживает)
const val ANSI_RESET = "\u001B[0m"
const val ANSI_GREEN = "\u001B[32m"
const val ANSI_YELLOW = "\u001B[33m"
const val ANSI_RED = "\u001B[31m"
const val ANSI_CYAN = "\u001B[36m"

// -------------------- Структура данных --------------------
data class Task(
    val id: Int,
    var title: String,
    var description: String,
    var priority: String,
    var dueDate: String,
    var isCompleted: Boolean,
    var category: String,
    val createdAt: String
)

// -------------------- Глобальные переменные --------------------
val tasks = mutableListOf<Task>()
val idCounter = AtomicInteger(1)

// -------------------- Вспомогательные функции --------------------
fun nowDateStr(): String = LocalDate.now().format(DATE_FORMAT)

fun parseDateStrict(dateStr: String): LocalDate? {
    return try {
        LocalDate.parse(dateStr, DATE_FORMAT)
    } catch (e: DateTimeParseException) {
        null
    }
}

fun formatTaskLine(t: Task): String {
    val status = if (t.isCompleted) "${ANSI_GREEN}✓${ANSI_RESET}" else " "
    val priorityEmoji = PRIORITY_EMOJI.getOrDefault(t.priority, "")
    val priorityColored = when (t.priority) {
        "Низкий" -> "${ANSI_CYAN}${t.priority}${ANSI_RESET}"
        "Средний" -> "${ANSI_YELLOW}${t.priority}${ANSI_RESET}"
        "Высокий" -> "${ANSI_RED}${t.priority}${ANSI_RESET}"
        "Срочный" -> "${ANSI_RED}${t.priority}${ANSI_RESET}"
        else -> t.priority
    }
    val overdue = if (!t.isCompleted && parseDateStrict(t.dueDate)?.isBefore(LocalDate.now()) == true) "⚠️" else " "
    return String.format(
        "%-4s %-2s %-4s %-20s %-10s %-10s %-12s %s",
        t.id, status, priorityEmoji, t.title.take(20), t.dueDate, priorityColored, t.category, overdue
    )
}

fun printHeader() {
    println("================================================================================")
    println("                              TaskMaster — Менеджер задач")
    println("================================================================================")
    println("ID   S  Pri  Title                Due Date   Priority   Category     ⚠ overdue")
    println("--------------------------------------------------------------------------------")
}

// -------------------- CRUD --------------------
fun createTask() {
    println("\n--- Добавление задачи ---")
    val id = idCounter.getAndIncrement()
    val title = promptNonEmpty("Название задачи (обязательно): ") ?: return

    print("Описание (опционально): ")
    val desc = readLine()?.trim() ?: ""
    val priority = promptChoice("Выберите приоритет", PRIORITIES) ?: return
    val category = promptCategory()
    val dueDate = promptValidDate("Дата выполнения (dd.MM.yyyy): ") ?: return
    val created = nowDateStr()
    val task = Task(id, title, desc, priority, dueDate, false, category, created)
    tasks.add(task)
    println("${ANSI_GREEN}Задача создана с ID ${task.id}${ANSI_RESET}")
}

fun listAllTasks(showOnly: String = "all") {
    println()
    printHeader()
    val filtered = when (showOnly) {
        "active" -> tasks.filter { !it.isCompleted }
        "done" -> tasks.filter { it.isCompleted }
        else -> tasks
    }
    if (filtered.isEmpty()) {
        println("Список задач пуст.")
        return
    }
    for (t in filtered) {
        println(formatTaskLine(t))
    }
}

fun editTask() {
    println("\n--- Редактирование задачи ---")
    val id = promptInt("Введите ID задачи для редактирования: ") ?: return
    val t = tasks.find { it.id == id }
    if (t == null) {
        println("Задача с ID $id не найдена.")
        return
    }
    if (t.isCompleted) {
        println("Нельзя редактировать выполненную задачу (ID $id).")
        return
    }
    println("Текущие значения (Enter — оставить):")
    print("Название [${t.title}]: ")
    val newTitle = readLine()?.trim()
    if (!newTitle.isNullOrEmpty()) {
        if (newTitle.isBlank()) {
            println("Название не может быть пустым.")
            return
        }
        t.title = newTitle
    }
    print("Описание [${t.description}]: ")
    val newDesc = readLine()?.trim()
    if (!newDesc.isNullOrEmpty()) t.description = newDesc
    println("Приоритет [${t.priority}]")
    val newPriority = promptChoiceAllowSkip("Выберите приоритет или Enter чтобы пропустить", PRIORITIES)
    if (newPriority != null) t.priority = newPriority
    println("Категория [${t.category}]")
    val newCategory = promptCategoryAllowSkip()
    if (newCategory != null) t.category = newCategory
    val newDue = promptValidDateAllowSkip("Дата выполнения [${t.dueDate}] (dd.MM.yyyy) или Enter: ")
    if (newDue != null) t.dueDate = newDue
    println("${ANSI_GREEN}Задача успешно обновлена.${ANSI_RESET}")
}

fun deleteTask() {
    println("\n--- Удаление задачи ---")
    val id = promptInt("Введите ID задачи для удаления: ") ?: return
    val t = tasks.find { it.id == id }
    if (t == null) {
        println("Задача с ID $id не найдена.")
        return
    }
    println("Вы хотите удалить задачу: ${t.title} (ID ${t.id})? (y/n)")
    when (readLine()?.trim()?.lowercase()) {
        "y", "yes", "д", "да" -> {
            tasks.remove(t)
            println("${ANSI_GREEN}Задача удалена.${ANSI_RESET}")
        }
        else -> println("Удаление отменено.")
    }
}

// -------------------- Статусы --------------------
fun markCompleted() {
    println("\n--- Отметить как выполненное ---")
    val id = promptInt("Введите ID задачи: ") ?: return
    val t = tasks.find { it.id == id }
    if (t == null) {
        println("Задача с ID $id не найдена.")
        return
    }
    if (t.isCompleted) {
        println("Задача уже отмечена как выполненная.")
        return
    }
    t.isCompleted = true
    println("${ANSI_GREEN}Задача ${t.id} помечена как выполненная.${ANSI_RESET}")
}

// -------------------- Поиск и фильтрация --------------------
fun searchTasks() {
    println("\n--- Поиск задач ---")
    print("Введите текст для поиска (по названию и описанию, регистронезависимо): ")
    val q = readLine()?.trim()?.lowercase() ?: ""
    if (q.isEmpty()) {
        println("Пустой запрос.")
        return
    }
    val found = tasks.filter { it.title.lowercase().contains(q) || it.description.lowercase().contains(q) }
    if (found.isEmpty()) {
        println("Ничего не найдено.")
        return
    }
    printHeader()
    found.forEach { println(formatTaskLine(it)) }
}

fun filterByAttributes() {
    println("\n--- Фильтрация задач ---")
    println("1) По категории  2) По приоритету  3) Просроченные  4) Возврат")
    when (readLine()?.trim()) {
        "1" -> {
            val cat = promptCategory()
            val found = tasks.filter { it.category.equals(cat, ignoreCase = true) }
            if (found.isEmpty()) println("Нет задач в категории $cat") else {
                printHeader()
                found.forEach { println(formatTaskLine(it)) }
            }
        }
        "2" -> {
            val pr = promptChoice("Выберите приоритет", PRIORITIES) ?: return
            val found = tasks.filter { it.priority == pr }
            if (found.isEmpty()) println("Нет задач с приоритетом $pr") else {
                printHeader()
                found.forEach { println(formatTaskLine(it)) }
            }
        }
        "3" -> {
            val now = LocalDate.now()
            val found = tasks.filter { !it.isCompleted && parseDateStrict(it.dueDate)?.isBefore(now) == true }
            if (found.isEmpty()) println("Нет просроченных задач.") else {
                printHeader()
                found.forEach { println(formatTaskLine(it)) }
            }
        }
        else -> return
    }
}

// -------------------- Аналитика --------------------
fun showStatistics() {
    println("\n--- Статистика ---")
    val total = tasks.size
    val done = tasks.count { it.isCompleted }
    val active = total - done
    val percent = if (total == 0) 0 else (done * 100) / total
    println("Всего задач: $total")

    println("Выполнено: $done")
    println("Активные: $active")
    println("Процент выполнения: $percent%")
    println("\nРаспределение по приоритетам:")
    for (p in PRIORITIES) {
        val cnt = tasks.count { it.priority == p }
        println(" - $p ${PRIORITY_EMOJI.getOrDefault(p, "")}: $cnt")
    }
    println("\nРаспределение по категориям:")
    val cats = tasks.groupingBy { it.category }.eachCount()
    for ((c, cnt) in cats) {
        println(" - $c: $cnt")
    }
    val overdue = tasks.count { !it.isCompleted && parseDateStrict(it.dueDate)?.isBefore(LocalDate.now()) == true }
    println("\nПросроченных задач: $overdue")
}

// -------------------- Реализация ввода --------------------
fun promptNonEmpty(prompt: String): String? {
    print(prompt)
    val s = readLine()?.trim()
    if (s.isNullOrEmpty()) {
        println("Операция отменена: поле не может быть пустым.")
        return null
    }
    return s
}

fun promptInt(prompt: String): Int? {
    print(prompt)
    val s = readLine()?.trim()
    return try {
        s?.toInt()
    } catch (e: Exception) {
        println("Некорректный ввод. Операция отменена.")
        null
    }
}

fun promptChoice(prompt: String, options: List<String>): String? {
    while (true) {
        println("$prompt:")

        for (i in options.indices) {
            val option = options[i]
            val emoji = PRIORITY_EMOJI[option] ?: ""
            println("${i + 1}) $option $emoji")
        }

        print("Выберите номер: ")
        val sel = readLine()?.trim()
        val idx = sel?.toIntOrNull()
        if (idx != null && idx in 1..options.size) return options[idx - 1]
        println("Неверный выбор. Повторите.")
    }
}

fun promptChoiceAllowSkip(prompt: String, options: List<String>): String? {
    println("$prompt (или Enter чтобы пропустить):")
    for (i in options.indices) {
        val option = options[i]
        val emoji = PRIORITY_EMOJI[option] ?: ""
        println("${i + 1}) $option $emoji")
    }
    print("Выберите номер или Enter: ")
    val sel = readLine()?.trim()
    if (sel.isNullOrEmpty()) return null

    val idx = sel.toIntOrNull()
    if (idx != null && idx in 1..options.size) return options[idx - 1]
    println("Неверный выбор — пропускаю.")
    return null
}

fun promptCategory(): String {
    while (true) {
        println("Категории:")
        var num = 1
        for (cat in CATEGORIES) {
            println("$num) $cat")
            num++
        }
        println("${CATEGORIES.size + 1}) Создать новую категорию")
        print("Выберите номер категории: ")
        val sel = readLine()?.trim()?.toIntOrNull()
        if (sel == null) {
            println("Неверный ввод.")
            continue
        }
        if (sel in 1..CATEGORIES.size) return CATEGORIES.elementAt(sel - 1)
        if (sel == CATEGORIES.size + 1) {
            print("Введите имя новой категории: ")
            val name = readLine()?.trim()
            if (!name.isNullOrEmpty()) {
                CATEGORIES.add(name)
                println("Категория '$name' добавлена.")
                return name
            } else println("Пустое имя — отмена.")
        } else println("Неверный выбор.")
    }
}

fun promptCategoryAllowSkip(): String? {
    println("Категории (Enter чтобы пропустить):")
    CATEGORIES.forEachIndexed { i, v -> println("${i + 1}) $v") }
    println("${CATEGORIES.size + 1}) Создать новую категорию")
    print("Выберите номер или Enter: ")
    val line = readLine()?.trim()
    if (line.isNullOrEmpty()) return null
    val sel = line.toIntOrNull()
    if (sel == null) return null
    if (sel in 1..CATEGORIES.size) return CATEGORIES.elementAt(sel - 1)
    if (sel == CATEGORIES.size + 1) {
        print("Введите имя новой категории: ")
        val name = readLine()?.trim()
        if (!name.isNullOrEmpty()) {
            CATEGORIES.add(name)
            println("Категория '$name' добавлена.")
            return name
        }
    }
    return null
}

fun promptValidDate(prompt: String): String? {
    while (true) {
        print(prompt)
        val s = readLine()?.trim() ?: ""
        val parsed = parseDateStrict(s)
        if (parsed == null) {
            println("Неверный формат даты. Ожидается dd.MM.yyyy")
            continue
        }
        return s
    }
}

fun promptValidDateAllowSkip(prompt: String): String? {
    print(prompt)
    val s = readLine()?.trim()
    if (s.isNullOrEmpty()) return null
    val parsed = parseDateStrict(s)
    if (parsed == null) {
        println("Неверный формат даты — пропускаю изменение.")
        return null
    }
    return s
}

// -------------------- Меню / Основной цикл --------------------
fun mainMenu() {
    while (true) {
        println("\n================ Главное меню ================")
        println("1) Добавить задачу")
        println("2) Просмотреть все задачи")
        println("3) Просмотреть только активные")
        println("4) Просмотреть выполненные")
        println("5) Редактировать задачу")
        println("6) Удалить задачу")
        println("7) Отметить как выполненное")
        println("8) Поиск задач")
        println("9) Фильтрация")
        println("10) Статистика / Аналитика")
        println("0) Выход")
        print("Выберите пункт: ")
        when (readLine()?.trim()) {
            "1" -> createTask()
            "2" -> listAllTasks("all")
            "3" -> listAllTasks("active")
            "4" -> listAllTasks("done")
            "5" -> editTask()
            "6" -> deleteTask()
            "7" -> markCompleted()
            "8" -> searchTasks()
            "9" -> filterByAttributes()
            "10" -> showStatistics()
            "0" -> {
                println("Выход. До встречи!")
                exitProcess(0)
            }
            else -> println("Неверный выбор.")
        }
    }
}

// Точка входа
fun main() {
    mainMenu()
}
