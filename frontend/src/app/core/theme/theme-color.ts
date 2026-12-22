// Lee un token de color del tema (ECharts dibuja en canvas y no entiende var(--...))
export function themeColor(token: string): string {
  return getComputedStyle(document.documentElement).getPropertyValue(token).trim();
}
