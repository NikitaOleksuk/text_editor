package com.editor.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Сервіс для роботи зі сніпетами коду.
 * Містить попередньо визначені шаблони та дозволяє керувати користувацькими.
 */
public class SnippetService {

    private final Map<String, String> snippets;

    public SnippetService() {
        this.snippets = new HashMap<>();
        initializeDefaultSnippets();
    }

    private void initializeDefaultSnippets() {
        snippets.put("sout", "System.out.println(\"$END$\");");
        snippets.put("psvm", "public static void main(String[] args) {\n    $END$\n}");
        snippets.put("fori", "for (int i = 0; i < $END$; i++) {\n    \n}");
        snippets.put("fore", "for (var item : $END$) {\n    \n}");
        snippets.put("ifn", "if ($END$ == null) {\n    \n}");
        snippets.put("inn", "if ($END$ != null) {\n    \n}");
        snippets.put("try", "try {\n    $END$\n} catch (Exception e) {\n    e.printStackTrace();\n}");
        snippets.put("itar", "for (int i = 0; i < array.length; i++) {\n    var element = array[i];\n    $END$\n}");
        snippets.put("cls", "public class $END$ {\n\n}");
        snippets.put("intf", "public interface $END$ {\n\n}");
    }

    /**
     * Розширює абревіатуру сніпету.
     * @param abbreviation абревіатура
     * @return шаблон сніпету або null, якщо не знайдено
     */
    public String expandSnippet(String abbreviation) {
        return snippets.get(abbreviation);
    }

    /**
     * Перевіряє, чи існує сніпет із заданою абревіатурою.
     * @param abbreviation абревіатура
     * @return true, якщо існує
     */
    public boolean hasSnippet(String abbreviation) {
        return snippets.containsKey(abbreviation);
    }

    /**
     * Додає новий або оновлює існуючий сніпет.
     * @param abbreviation абревіатура
     * @param template шаблон сніпету
     */
    public void addSnippet(String abbreviation, String template) {
        snippets.put(abbreviation, template);
    }

    /**
     * Видаляє сніпет за абревіатурою.
     * @param abbreviation абревіатура
     */
    public void removeSnippet(String abbreviation) {
        snippets.remove(abbreviation);
    }

    /**
     * Повертає всі доступні сніпети.
     * @return мапа сніпетів
     */
    public Map<String, String> getAllSnippets() {
        return new HashMap<>(snippets);
    }

    /**
     * Повертає список абревіатур сніпетів, що починаються з вказаного префіксу.
     * Призначено для підтримки автодоповнення.
     * @param prefix префікс
     * @return список відповідних абревіатур
     */
    public List<String> getMatchingSnippets(String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            return new ArrayList<>();
        }
        return snippets.keySet().stream()
                .filter(k -> k.startsWith(prefix))
                .collect(Collectors.toList());
    }
}
