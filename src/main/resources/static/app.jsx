const { useState, useEffect, useRef } = React;
const { motion, AnimatePresence } = window.Motion;

// --- Components ---

const StatsCard = ({ label, value, color }) => (
    <motion.div
        className="stat-card"
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        whileHover={{ scale: 1.02 }}
    >
        <div className="stat-label">{label}</div>
        <div className="stat-value" style={{ color }}>{value}</div>
    </motion.div>
);

const JobItem = ({ job }) => (
    <motion.div
        className="job-item"
        layout
        initial={{ opacity: 0, x: -20 }}
        animate={{ opacity: 1, x: 0 }}
        exit={{ opacity: 0, x: 20 }}
        transition={{ duration: 0.2 }}
    >
        <div className="job-info">
            <span className="job-type">{job.type}</span>
            <span className="job-id">ID: {job.id.substring(0, 8)}...</span>
        </div>
        <div className="job-status-container">
            {job.retries > 0 && (
                <span className="job-retries">Retry: {job.retries}</span>
            )}
            <span className={`job-status status-${job.status}`}>
                {job.status}
            </span>
        </div>
    </motion.div>
);

const JobForm = ({ onSubmit, isSubmitting }) => {
    const [type, setType] = useState('EMAIL_DELIVERY');
    const [payload, setPayload] = useState('{"to": "user@example.com"}');

    const handleSubmit = (e) => {
        e.preventDefault();
        onSubmit({ type, payload });
    };

    return (
        <div className="submission-card">
            <h2>Submit New Job</h2>
            <form onSubmit={handleSubmit}>
                <div className="form-group">
                    <label>Job Type</label>
                    <select value={type} onChange={(e) => setType(e.target.value)}>
                        <option value="EMAIL_DELIVERY">Email Delivery</option>
                        <option value="IMAGE_PROCESSING">Image Processing</option>
                        <option value="DATA_REPORT">Data Report</option>
                        <option value="FAIL_TEST">Simulate Failure (Test Retry/DLQ)</option>
                    </select>
                </div>
                <div className="form-group">
                    <label>Payload (JSON)</label>
                    <textarea
                        rows="4"
                        value={payload}
                        onChange={(e) => setPayload(e.target.value)}
                    />
                </div>
                <button
                    type="submit"
                    className="btn-primary"
                    disabled={isSubmitting}
                >
                    {isSubmitting ? 'Submitting...' : 'Submit Job'}
                </button>
            </form>
        </div>
    );
};

// --- Main App ---

const App = () => {
    const [jobs, setJobs] = useState([]);
    const [stats, setStats] = useState({ pending: 0, running: 0, completed: 0, failed: 0 });
    const [isConnected, setIsConnected] = useState(false);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const stompClientRef = useRef(null);

    // Initial Fetch
    const fetchInitialData = async () => {
        try {
            const [jobsRes, statsRes] = await Promise.all([
                fetch('/api/jobs'),
                fetch('/api/stats')
            ]);
            const jobsData = await jobsRes.json();
            const statsData = await statsRes.json();
            setJobs(jobsData);
            setStats(statsData);
        } catch (error) {
            console.error("Failed to fetch initial data:", error);
        }
    };

    // WebSocket Connection
    useEffect(() => {
        fetchInitialData();

        const socket = new SockJS('/ws');
        const client = Stomp.over(socket);
        client.debug = null; // Quiet mode

        client.connect({}, () => {
            setIsConnected(true);
            console.log("WebSocket Connected");

            // Subscribe to Job Updates
            client.subscribe('/topic/jobs', (message) => {
                const updatedJob = JSON.parse(message.body);
                setJobs(prev => {
                    const exists = prev.find(j => j.id === updatedJob.id);
                    if (exists) {
                        return prev.map(j => j.id === updatedJob.id ? updatedJob : j);
                    }
                    return [updatedJob, ...prev].slice(0, 50); // Keep top 50
                });
                // Refresh stats on any job update
                fetch('/api/stats').then(res => res.json()).then(setStats);
            });

            // Subscribe to Stats Updates (Explicit)
            client.subscribe('/topic/stats', () => {
                fetch('/api/stats').then(res => res.json()).then(setStats);
            });

        }, (error) => {
            console.error("WebSocket Error:", error);
            setIsConnected(false);
        });

        stompClientRef.current = client;

        return () => {
            if (client) client.disconnect();
        };
    }, []);

    const handleSubmitJob = async (jobData) => {
        setIsSubmitting(true);
        try {
            const res = await fetch('/api/jobs', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'X-User-ID': 'demo-user' // Fixed user ID to demonstrate rate limiting
                },
                body: JSON.stringify(jobData)
            });
            if (!res.ok) {
                const errorData = await res.json();
                throw new Error(errorData.message || 'Submission failed');
            }
        } catch (error) {
            alert("⚠️ " + error.message);
        } finally {
            setIsSubmitting(false);
        }
    };

    return (
        <div className="container">
            <header>
                <motion.h1
                    initial={{ opacity: 0, x: -20 }}
                    animate={{ opacity: 1, x: 0 }}
                >
                    Task Queue
                </motion.h1>
                <div className="status-badge">
                    <div className={`status-dot ${isConnected ? 'connected' : ''}`}></div>
                    {isConnected ? 'Live Connected' : 'Connecting...'}
                </div>
            </header>

            <div className="stats-grid">
                <StatsCard label="Pending" value={stats.pending} color="var(--warning)" />
                <StatsCard label="Running" value={stats.running} color="var(--primary)" />
                <StatsCard label="Completed" value={stats.completed} color="var(--success)" />
                <StatsCard label="Failed" value={stats.failed} color="var(--error)" />
            </div>

            <div className="main-content">
                <JobForm onSubmit={handleSubmitJob} isSubmitting={isSubmitting} />

                <div className="job-list-container">
                    <div className="job-list-header">
                        <h2>Recent Jobs</h2>
                        <span style={{ color: 'var(--text-muted)' }}>{jobs.length} items</span>
                    </div>
                    <div className="job-list">
                        <AnimatePresence>
                            {jobs.map(job => (
                                <JobItem key={job.id} job={job} />
                            ))}
                        </AnimatePresence>
                        {jobs.length === 0 && (
                            <div style={{ padding: '2rem', textAlign: 'center', color: 'var(--text-muted)' }}>
                                No jobs found. Submit one to get started!
                            </div>
                        )}
                    </div>
                </div>
            </div>
        </div>
    );
};

const root = ReactDOM.createRoot(document.getElementById('root'));
root.render(<App />);
