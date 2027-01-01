package com.noemmang.yoofinans.identity.adapter.out;

// Datos de un correo y sus dos versiones, HTML y texto plano; la caja del instrumento se omite si name es null
record EmailContent(String icon, String title, String subtitle, String name, String detail, String value,
                    String button, String link, String footer) {

    // Diseño con tablas y estilos en línea, que es lo que respetan los clientes de correo
    String html() {
        String box = name == null ? "" : """
                <tr><td style="padding:24px 0 0">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:#21140d;border:1px solid #5a3d2f;border-radius:14px">
                <tr><td style="padding:16px;text-align:left;color:#fff8ec;font-size:15px;font-weight:bold">%s
                <div style="padding-top:4px;color:#cbb8a6;font-size:13px;font-weight:normal">%s</div></td>
                <td style="padding:16px;text-align:right;white-space:nowrap;color:#efa459;font-size:18px;font-weight:bold">%s</td></tr>
                </table></td></tr>
                """.formatted(escape(name), escape(detail), escape(value));
        return """
                <!doctype html>
                <html><body style="margin:0;padding:0;background:#21140d">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:#21140d;font-family:Segoe UI,Arial,sans-serif">
                <tr><td align="center" style="padding:32px 12px">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:520px;background:#3b241a;border:1px solid #5a3d2f;border-radius:20px">
                <tr><td style="padding:36px 32px;text-align:center">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0">
                <tr><td align="center"><div style="width:72px;height:72px;line-height:72px;border-radius:36px;background:#21140d;color:#efa459;font-size:28px">%s</div></td></tr>
                <tr><td style="padding-top:20px;color:#fff8ec;font-size:22px;font-weight:bold">%s</td></tr>
                <tr><td style="padding-top:10px;color:#cbb8a6;font-size:15px;line-height:22px">%s</td></tr>
                %s
                <tr><td style="padding-top:24px"><a href="%s" style="display:block;padding:16px;border-radius:12px;background:#efa459;color:#21140d;font-size:16px;font-weight:bold;text-decoration:none">%s</a></td></tr>
                <tr><td style="padding-top:24px;color:#cbb8a6;font-size:12px">%s</td></tr>
                </table></td></tr></table></td></tr></table></body></html>
                """.formatted(icon, escape(title), escape(subtitle), box, escape(link), escape(button), escape(footer));
    }

    // Versión para clientes sin HTML
    String text() {
        String box = name == null ? "" : name + " (" + detail + ")" + (value.isEmpty() ? "" : ": " + value) + "\n\n";
        return title + "\n\n" + subtitle + "\n\n" + box + link + "\n\n" + footer;
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
