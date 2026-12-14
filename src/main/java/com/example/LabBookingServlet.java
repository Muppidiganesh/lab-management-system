package com.example;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/bookings")
public class LabBookingServlet extends HttpServlet {

    private static class Booking {
        final int id;
        final String labName;
        final String bookedBy;
        final String date;
        final String timeSlot;
        final String purpose;

        Booking(int id, String labName, String bookedBy, String date, String timeSlot, String purpose) {
            this.id = id;
            this.labName = labName;
            this.bookedBy = bookedBy;
            this.date = date;
            this.timeSlot = timeSlot;
            this.purpose = purpose;
        }
    }

    private static final List<Booking> BOOKINGS = new CopyOnWriteArrayList<>();
    private static final AtomicInteger ID_GEN = new AtomicInteger(1001);

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String action = req.getParameter("action");

        if ("cancel".equals(action)) {
            String idStr = req.getParameter("id");
            if (idStr != null) {
                try {
                    int id = Integer.parseInt(idStr);
                    BOOKINGS.removeIf(b -> b.id == id);
                } catch (NumberFormatException ignored) {
                }
            }
            resp.sendRedirect("bookings");
            return;
        }

        String labName = req.getParameter("labName");
        String bookedBy = req.getParameter("bookedBy");
        String date = req.getParameter("date");
        String timeSlot = req.getParameter("timeSlot");
        String purpose = req.getParameter("purpose");

        if (labName != null && !labName.isBlank()
                && bookedBy != null && !bookedBy.isBlank()
                && date != null && !date.isBlank()
                && timeSlot != null && !timeSlot.isBlank()) {

            boolean conflict = BOOKINGS.stream().anyMatch(b ->
                    b.labName.equalsIgnoreCase(labName.trim())
                    && b.date.equals(date.trim())
                    && b.timeSlot.equalsIgnoreCase(timeSlot.trim()));

            if (conflict) {
                resp.sendRedirect("bookings?error=conflict");
                return;
            }

            BOOKINGS.add(new Booking(
                    ID_GEN.getAndIncrement(),
                    labName.trim(),
                    bookedBy.trim(),
                    date.trim(),
                    timeSlot.trim(),
                    (purpose == null || purpose.isBlank()) ? "Lab Session" : purpose.trim()
            ));
        }

        resp.sendRedirect("bookings");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        resp.setContentType("text/html;charset=UTF-8");
        boolean conflictError = "conflict".equals(req.getParameter("error"));

        try (PrintWriter out = resp.getWriter()) {
            out.println("<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'>");
            out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
            out.println("<title>Lab Booking Schedule</title>");
            out.println("<style>");
            out.println("body{font-family:system-ui,-apple-system,sans-serif;background:#f1f5f9;color:#0f172a;margin:0;padding:2rem 1rem;}");
            out.println(".wrap{max-width:860px;margin:0 auto;background:#fff;padding:2rem;border-radius:12px;box-shadow:0 4px 16px rgba(0,0,0,.07);}");
            out.println(".top{display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:1rem;margin-bottom:1.25rem;}");
            out.println(".badge{background:#dcfce7;color:#166534;padding:.45rem .9rem;border-radius:8px;font-weight:700;font-size:.9rem;}");
            out.println(".alert{background:#fee2e2;color:#991b1b;padding:.85rem 1rem;border-radius:8px;margin-bottom:1rem;font-weight:600;}");
            out.println("table{width:100%;border-collapse:collapse;margin-top:1rem;}");
            out.println("th,td{padding:.75rem;text-align:left;border-bottom:1px solid #e2e8f0;font-size:.95rem;}");
            out.println("th{background:#f8fafc;color:#475569;font-size:.82rem;text-transform:uppercase;}");
            out.println(".btn{display:inline-block;background:#2563eb;color:#fff;text-decoration:none;padding:.65rem 1.2rem;border-radius:8px;font-weight:600;border:none;cursor:pointer;}");
            out.println(".btn-del{background:#ef4444;padding:.4rem .75rem;font-size:.82rem;}");
            out.println("</style></head><body><div class='wrap'>");
            out.println("<div class='top'><h2>Lab Booking Schedule</h2>");
            out.println("<div class='badge'>Active Bookings: " + BOOKINGS.size() + "</div></div>");

            if (conflictError) {
                out.println("<div class='alert'>Slot Unavailable: That lab is already booked for the selected date and time slot.</div>");
            }

            if (BOOKINGS.isEmpty()) {
                out.println("<p style='color:#64748b;'>No lab slots booked yet. Reserve a lab slot to see it listed here.</p>");
            } else {
                out.println("<table><thead><tr><th>ID</th><th>Lab</th><th>Booked By</th><th>Date</th><th>Time Slot</th><th>Purpose</th><th>Action</th></tr></thead><tbody>");
                for (Booking b : BOOKINGS) {
                    out.printf("<tr><td>#%d</td><td><strong>%s</strong></td><td>%s</td><td>%s</td><td>%s</td><td>%s</td>",
                            b.id, escapeHtml(b.labName), escapeHtml(b.bookedBy), escapeHtml(b.date), escapeHtml(b.timeSlot), escapeHtml(b.purpose));
                    out.println("<td><form action='bookings' method='post' style='margin:0;'>"
                            + "<input type='hidden' name='action' value='cancel'>"
                            + "<input type='hidden' name='id' value='" + b.id + "'>"
                            + "<button class='btn btn-del' type='submit'>Cancel</button></form></td></tr>");
                }
                out.println("</tbody></table>");
            }

            out.println("<div style='margin-top:1.5rem;'><a class='btn' href='index.html'>+ Book Another Lab Slot</a></div>");
            out.println("</div></body></html>");
        }
    }

    private String escapeHtml(String input) {
        return input.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;");
    }
}
