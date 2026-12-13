package clinic.controller;

import clinic.AppContext;
import clinic.exception.ClinicException;
import clinic.service.DailyReport;
import java.io.File;
import java.time.LocalDate;

public class ReportController {
    private final AppContext ctx;
    public ReportController(AppContext ctx) { this.ctx = ctx; }
    /** doctorId = null for the whole clinic. */
    public DailyReport build(LocalDate d, Integer doctorId) throws ClinicException { return ctx.reports.build(d, doctorId); }
    public File exportText(DailyReport r) throws ClinicException { return ctx.reportWriter.writeText(r); }
    public File exportCsv(DailyReport r) throws ClinicException { return ctx.reportWriter.writeCsv(r); }
}
