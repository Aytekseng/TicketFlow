import { ReactNode, useEffect, useState } from "react";
import { faChartBar } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../api/axiosInstance";
import { ApiResponse, ReportSummary } from "../types";
import { STATUS_LABELS, TicketStatus } from "../utils/ticketStatus";
import { PRIORITIES, PRIORITY_LABELS } from "../utils/ticketPriority";
import { PageHeader } from "../components/ui/PageHeader";
import { AvailabilityBadge } from "../components/ui/Badge";
import { Loading, PageError } from "../components/ui/Feedback";

const STATUS_ORDER: TicketStatus[] = ["NEW", "IN_PROGRESS", "WAITING_FOR_CUSTOMER", "RESOLVED", "CLOSED", "CANCELLED"];

/** Minutes as "2g 3sa", "5sa 10dk" or "40dk". */
const formatDuration = (minutes: number) => {
    const days = Math.floor(minutes / 1440);
    const hours = Math.floor((minutes % 1440) / 60);
    const mins = minutes % 60;
    if (days > 0) return `${days}g ${hours}sa`;
    if (hours > 0) return `${hours}sa ${mins}dk`;
    return `${mins}dk`;
};

const StatTile = ({ label, value, hint, tone = "default" }: { label: string; value: ReactNode; hint?: string; tone?: "default" | "danger" | "success" }) => {
    const valueColor = tone === "danger" ? "text-red-600" : tone === "success" ? "text-green-600" : "text-gray-900";
    return (
        <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm">
            <p className="text-xs font-black text-gray-400 uppercase tracking-wider">{label}</p>
            <p className={`text-3xl font-black mt-2 ${valueColor}`}>{value}</p>
            {hint && <p className="text-xs text-gray-400 font-medium mt-1">{hint}</p>}
        </div>
    );
};

/** Horizontal bar list; widths are relative to the largest value. */
const BarList = ({ title, rows }: { title: string; rows: { label: string; value: number }[] }) => {
    const max = Math.max(1, ...rows.map(r => r.value));
    return (
        <div className="bg-white rounded-2xl p-6 border border-gray-100 shadow-sm">
            <h3 className="text-lg font-black text-gray-800 mb-4">{title}</h3>
            <div className="space-y-3">
                {rows.map(row => (
                    <div key={row.label} className="grid grid-cols-[8rem_1fr_2.5rem] sm:grid-cols-[10rem_1fr_3rem] items-center gap-3 text-sm">
                        <span className="font-bold text-gray-600 truncate">{row.label}</span>
                        <div className="h-3 bg-gray-100 rounded-full overflow-hidden">
                            <div className="h-full bg-blue-600 rounded-full" style={{ width: `${(row.value / max) * 100}%` }} />
                        </div>
                        <span className="font-black text-gray-800 text-right">{row.value}</span>
                    </div>
                ))}
            </div>
        </div>
    );
};

const Reports = () => {
    const [report, setReport] = useState<ReportSummary | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        api.get<ApiResponse<ReportSummary>>("/reports/summary")
            .then(res => setReport(res.data.data))
            .catch(err => setError(getErrorMessage(err, "Rapor yüklenemedi!")))
            .finally(() => setLoading(false));
    }, []);

    if (loading) return <Loading text="Rapor hazırlanıyor..." />;
    if (error || !report) return <PageError message={error || "Rapor yüklenemedi!"} />;

    const resolvedHint = `${report.resolvedWithTimestamp} çözülmüş bilete göre`;

    return (
        <div className="max-w-7xl mx-auto">
            <PageHeader icon={faChartBar} title="Raporlar" subtitle="Bilet, SLA ve ekip iş yükü özeti (tüm zamanlar)." />

            <div className="grid grid-cols-2 lg:grid-cols-5 gap-4 mb-8">
                <StatTile label="Toplam Bilet" value={report.totalTickets} />
                <StatTile label="Açık Bilet" value={report.openTickets} hint="Yeni, işlemde veya müşteri bekleniyor" />
                <StatTile label="SLA Aşan Açık" value={report.openSlaBreached} tone={report.openSlaBreached > 0 ? "danger" : "default"} />
                <StatTile
                    label="SLA Uyum Oranı"
                    value={report.slaCompliancePercent !== null ? `%${report.slaCompliancePercent}` : "-"}
                    hint={report.slaCompliancePercent !== null ? resolvedHint : "Henüz veri yok"}
                    tone={report.slaCompliancePercent !== null && report.slaCompliancePercent >= 90 ? "success" : "default"}
                />
                <StatTile
                    label="Ort. Çözüm Süresi"
                    value={report.averageResolutionMinutes !== null ? formatDuration(report.averageResolutionMinutes) : "-"}
                    hint={report.averageResolutionMinutes !== null ? resolvedHint : "Henüz veri yok"}
                />
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-8">
                <BarList title="Duruma Göre" rows={STATUS_ORDER.map(s => ({ label: STATUS_LABELS[s], value: report.byStatus[s] ?? 0 }))} />
                <BarList title="Önceliğe Göre" rows={[...PRIORITIES].reverse().map(p => ({ label: PRIORITY_LABELS[p], value: report.byPriority[p] ?? 0 }))} />
            </div>

            <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
                <h3 className="text-lg font-black text-gray-800 p-6 pb-4">Destek Uzmanları</h3>
                {report.agents.length === 0 ? (
                    <p className="px-6 pb-6 text-sm text-gray-500 italic">Kayıtlı destek uzmanı yok.</p>
                ) : (
                    <div className="overflow-x-auto">
                        <table className="w-full text-sm">
                            <thead className="bg-gray-50 text-xs font-black text-gray-400 uppercase tracking-wider">
                                <tr>
                                    <th className="text-left px-6 py-3">Uzman</th>
                                    <th className="text-left px-6 py-3">Durum</th>
                                    <th className="text-right px-6 py-3">Açık Bilet</th>
                                    <th className="text-right px-6 py-3">Çözülen</th>
                                    <th className="text-right px-6 py-3">Toplam Efor</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-gray-50">
                                {report.agents.map(agent => (
                                    <tr key={agent.id}>
                                        <td className="px-6 py-3 font-bold text-gray-800 whitespace-nowrap">{agent.fullName}</td>
                                        <td className="px-6 py-3"><AvailabilityBadge available={agent.available} /></td>
                                        <td className="px-6 py-3 text-right font-bold">{agent.openTickets}</td>
                                        <td className="px-6 py-3 text-right font-bold">{agent.resolvedTickets}</td>
                                        <td className="px-6 py-3 text-right font-bold whitespace-nowrap">{formatDuration(agent.worklogMinutes)}</td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </div>
        </div>
    );
};

export default Reports;
