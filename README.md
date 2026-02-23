# Burp Extension: Disable "Clear history" in Proxy > HTTP history

This extension disables the `Clear history` context-menu item when you right-click inside **Proxy > HTTP history**.

## Build

```bash
mvn clean package
```

The output jar will be at:

`target/burp-disable-clear-history-1.0.0.jar`

## Load in Burp Suite

1. Open **Extensions**.
2. Click **Add**.
3. Extension type: **Java**.
4. Select the built jar file.

## Notes

- The extension does not remove the menu item; it disables it.
- Matching is based on the English label `Clear history` and tab titles `Proxy` / `HTTP history`.
