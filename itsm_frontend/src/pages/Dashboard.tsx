import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faClock, faClipboardList, faInbox, faArrowRight, faPlus, faEdit, faMagnifyingGlass, faXmark } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../api/axiosInstance";
import { formatDateTime, isFinalStatus } from "../utils/ticketStatus";
import { ApiResponse, Ticket } from "../types";
import { PageHeader } from "../components/ui/PageHeader";
import { IconButton, LinkButton } from "../components/ui/Button";
import { PriorityBadge, SlaBreachedBadge, TicketStatusBadge } from "../components/ui/Badge";
import { EmptyState, ErrorAlert, Loading, PageError } from "../components/ui/Feedback";
import { inputClass } from "../components/ui/formStyles";

const MIN_QUERY_LENGTH = 2;
const SEARCH_DELAY_MS = 400;

/** Answer of one search, kept together with the text it belongs to. */
interface SearchResult {
    query: string;
    tickets: Ticket[] | null;
    error: string | null;
}

const Dashboard = () => {
    const navigate = useNavigate();
    const [tickets, setTickets] = useState<Ticket[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    // search: results replace the list while a query is active
    const [query, setQuery] = useState("");
    const [search, setSearch] = useState<SearchResult | null>(null);
    const searchText = query.trim();
    const searchActive = searchText.length >= MIN_QUERY_LENGTH;
    // an answer for an older text (typed over, or late) is simply not used
    const currentSearch = searchActive && search?.query === searchText ? search : null;
    const searching = searchActive && currentSearch === null;
    const results = currentSearch?.tickets ?? null;
    const searchError = currentSearch?.error ?? null;

    useEffect(() => {
        api.get<ApiResponse<Ticket[]>>("/tickets")
            .then(response => setTickets(response.data.data))
            .catch(err => setError(getErrorMessage(err, "Biletler yüklenemedi. Sunucu bağlantısı reddedildi!")))
            .finally(() => setLoading(false));
    }, []);

    useEffect(() => {
        if (!searchActive) return;
        // wait until the user stops typing
        const timer = setTimeout(() => {
            api.get<ApiResponse<Ticket[]>>("/tickets/search", { params: { q: searchText } })
                .then(response => setSearch({ query: searchText, tickets: response.data.data, error: null }))
                .catch(err => setSearch({ query: searchText, tickets: null, error: getErrorMessage(err, "Arama yapılamadı.") }));
        }, SEARCH_DELAY_MS);
        return () => clearTimeout(timer);
    }, [searchActive, searchText]);

    if (loading) return <Loading text="Biletler taranıyor..." />;
    if (error) return <PageError message={error} />;

    return (
        <div className="max-w-7xl mx-auto">
            <PageHeader
                icon={faClipboardList}
                title="Biletlerim"
                subtitle="Sistemdeki aktif ve geçmiş talepleriniz."
                actions={<LinkButton to="/tickets/create" icon={faPlus}>Yeni Bilet Oluştur</LinkButton>}
            />

            {tickets.length > 0 && (
                <div className="mb-6">
                    <div className="relative">
                        <FontAwesomeIcon icon={faMagnifyingGlass} className="absolute left-5 top-1/2 -translate-y-1/2 text-gray-400" />
                        <input
                            type="text"
                            enterKeyHint="search"
                            value={query}
                            onChange={e => setQuery(e.target.value)}
                            placeholder="Başlık, açıklama veya bilet numarası (#…) ile ara"
                            aria-label="Biletlerde ara"
                            maxLength={100}
                            className={`${inputClass} pl-12 pr-12`}
                        />
                        {query && (
                            <button
                                type="button"
                                onClick={() => setQuery("")}
                                aria-label="Aramayı temizle"
                                className="absolute right-4 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-700 p-1"
                            >
                                <FontAwesomeIcon icon={faXmark} />
                            </button>
                        )}
                    </div>
                    <p className="text-xs text-gray-400 font-medium mt-2 ml-1 min-h-4">
                        {searching ? "Aranıyor..." : results ? `${results.length} sonuç` : ""}
                    </p>
                    {searchError && <ErrorAlert message={searchError} onClose={() => setSearch(s => s && { ...s, error: null })} className="mt-2" />}
                </div>
            )}

            {results !== null && results.length === 0 ? (
                <EmptyState
                    icon={faMagnifyingGlass}
                    title="Sonuç Bulunamadı"
                    description={`"${searchText}" ile eşleşen bir bilet yok.`}
                />
            ) : tickets.length === 0 ? (
                <EmptyState
                    icon={faInbox}
                    title="Henüz Bir Bilet Yok!"
                    description="Sistemde size ait veya atanmış herhangi bir destek talebi bulunmuyor."
                />
            ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-6">
                    {(results ?? tickets).map(ticket => (
                        <Link
                            key={ticket.uuid}
                            to={`/tickets/${ticket.uuid}`}
                            className="bg-white rounded-3xl p-6 border border-gray-100 shadow-sm hover:shadow-xl hover:border-blue-100 transition-all duration-300 group flex flex-col h-full min-w-0"
                        >
                            <div className="flex justify-between items-start gap-2 mb-4">
                                <div className="flex flex-wrap items-center gap-2 min-w-0">
                                    <span className="text-xs font-black text-gray-400 bg-gray-50 px-2 py-1 rounded-lg">#{ticket.uuid.substring(0, 8)}</span>
                                    <PriorityBadge value={ticket.priority} size="xs" />
                                    {ticket.slaBreached && <SlaBreachedBadge />}
                                </div>
                                {!isFinalStatus(ticket.status) && (
                                    <IconButton
                                        icon={faEdit}
                                        label="Düzenle"
                                        className="shrink-0"
                                        onClick={(e) => {
                                            e.preventDefault();
                                            e.stopPropagation();
                                            navigate(`/tickets/update/${ticket.uuid}`);
                                        }}
                                    />
                                )}
                            </div>
                            <div className="flex-1 min-w-0">
                                <h2 className="text-lg font-black text-gray-900 mb-2 group-hover:text-blue-600 transition-colors line-clamp-1">
                                    {ticket.title}
                                </h2>
                                <p className="text-gray-500 mb-3 font-medium text-sm line-clamp-2 leading-relaxed break-words">
                                    {ticket.description}
                                </p>
                                <p className="text-xs text-gray-400 font-medium mb-4">
                                    {ticket.createdBy?.fullName || "Bilinmiyor"} · {formatDateTime(ticket.createdAt)}
                                </p>
                            </div>
                            <div className="flex justify-between items-center gap-2 pt-4 border-t border-gray-50 mt-auto">
                                <div className="flex items-center gap-1.5 min-w-0">
                                    <FontAwesomeIcon icon={faClock} className="text-gray-400 text-xs" />
                                    <TicketStatusBadge value={ticket.status} />
                                </div>
                                <div className="text-blue-600 text-sm font-bold hidden sm:flex items-center gap-2 opacity-0 group-hover:opacity-100 transition-opacity">
                                    İncele
                                    <FontAwesomeIcon icon={faArrowRight} />
                                </div>
                            </div>
                        </Link>
                    ))}
                </div>
            )}
        </div>
    );
};

export default Dashboard;
