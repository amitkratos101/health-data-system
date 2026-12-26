/**
 * STRATOS Chart.js Management & Visualization Engine
 */

const Charts = {
    instances: {},

    destroyChart(id) {
        if (this.instances[id]) {
            this.instances[id].destroy();
            delete this.instances[id];
        }
    },

    /**
     * 1. Tyre Degradation Curves Chart
     * Plots pace offset vs tyre age for Soft, Medium, and Hard compounds.
     */
    renderTyreDegradation(canvasId, tyreList) {
        this.destroyChart(canvasId);
        const ctx = document.getElementById(canvasId)?.getContext('2d');
        if (!ctx) return;

        const maxLaps = 50;
        const labels = Array.from({ length: maxLaps }, (_, i) => `Lap ${i + 1}`);

        const datasets = tyreList.map(tyre => {
            const data = [];
            for (let lap = 1; lap <= maxLaps; lap++) {
                let delta = tyre.basePaceDelta + (lap * tyre.degradationPerLap);
                if (lap > tyre.cliffLap) {
                    const over = lap - tyre.cliffLap;
                    delta += Math.pow(over, 1.8) * tyre.cliffPenaltyPerLap;
                }
                data.push(parseFloat(delta.toFixed(3)));
            }

            return {
                label: `${tyre.compoundName} (Cliff at L${tyre.cliffLap})`,
                data: data,
                borderColor: tyre.colourHex,
                backgroundColor: tyre.colourHex + '22',
                borderWidth: 2.5,
                tension: 0.3,
                pointRadius: (ctx) => {
                    const index = ctx.dataIndex;
                    return (index + 1 === tyre.cliffLap) ? 6 : 0;
                },
                pointHoverRadius: 6,
                pointBackgroundColor: tyre.colourHex
            };
        });

        this.instances[canvasId] = new Chart(ctx, {
            type: 'line',
            data: { labels, datasets },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                interaction: { mode: 'index', intersect: false },
                plugins: {
                    legend: {
                        labels: { color: '#94a3b8', font: { family: 'Inter', size: 12 } }
                    },
                    tooltip: {
                        backgroundColor: '#1a202c',
                        titleColor: '#f0f4fc',
                        bodyColor: '#94a3b8',
                        borderColor: '#3a4760',
                        borderWidth: 1,
                        callbacks: {
                            label: (context) => `${context.dataset.label}: +${context.parsed.y}s`
                        }
                    }
                },
                scales: {
                    x: {
                        grid: { color: 'rgba(255, 255, 255, 0.05)' },
                        ticks: { color: '#64748b', maxTicksLimit: 12 }
                    },
                    y: {
                        title: { display: true, text: 'Pace Offset (Seconds)', color: '#94a3b8' },
                        grid: { color: 'rgba(255, 255, 255, 0.05)' },
                        ticks: { color: '#64748b' }
                    }
                }
            }
        });
    },

    /**
     * 2. Lap-by-Lap Race Pace Comparison Chart
     */
    renderLapProgression(canvasId, strategies) {
        this.destroyChart(canvasId);
        const ctx = document.getElementById(canvasId)?.getContext('2d');
        if (!ctx || !strategies || strategies.length === 0) return;

        const maxLaps = strategies[0].simulationLaps?.length || 50;
        const labels = Array.from({ length: maxLaps }, (_, i) => `${i + 1}`);

        const colors = ['#e10600', '#00f0ff', '#f59e0b', '#10b981', '#8b5cf6'];

        const datasets = strategies.map((strat, idx) => {
            const data = (strat.simulationLaps || []).map(l => l.lapTimeSeconds);
            const color = colors[idx % colors.length];

            return {
                label: strat.strategyName,
                data: data,
                borderColor: color,
                backgroundColor: color + '15',
                borderWidth: strat.isRecommended ? 2.5 : 1.5,
                borderDash: strat.isRecommended ? [] : [4, 4],
                tension: 0.2,
                pointRadius: (context) => {
                    const lapObj = strat.simulationLaps ? strat.simulationLaps[context.dataIndex] : null;
                    return (lapObj && lapObj.isPitLap) ? 5 : 0;
                },
                pointBackgroundColor: '#ffffff'
            };
        });

        this.instances[canvasId] = new Chart(ctx, {
            type: 'line',
            data: { labels, datasets },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                interaction: { mode: 'index', intersect: false },
                plugins: {
                    legend: {
                        labels: { color: '#94a3b8', font: { family: 'Inter', size: 11 } }
                    },
                    tooltip: {
                        backgroundColor: '#1a202c',
                        titleColor: '#f0f4fc',
                        bodyColor: '#cbd5e1',
                        borderColor: '#3a4760',
                        borderWidth: 1,
                        callbacks: {
                            label: (c) => `${c.dataset.label}: ${c.parsed.y}s`
                        }
                    }
                },
                scales: {
                    x: {
                        title: { display: true, text: 'Lap Number', color: '#94a3b8' },
                        grid: { color: 'rgba(255, 255, 255, 0.05)' },
                        ticks: { color: '#64748b', maxTicksLimit: 15 }
                    },
                    y: {
                        title: { display: true, text: 'Lap Time (Seconds)', color: '#94a3b8' },
                        grid: { color: 'rgba(255, 255, 255, 0.05)' },
                        ticks: { color: '#64748b' }
                    }
                }
            }
        });
    },

    /**
     * 3. Cumulative Race Time Delta Chart (relative to optimal strategy)
     */
    renderCumulativeDelta(canvasId, strategies) {
        this.destroyChart(canvasId);
        const ctx = document.getElementById(canvasId)?.getContext('2d');
        if (!ctx || !strategies || strategies.length === 0) return;

        const optimal = strategies.find(s => s.isRecommended) || strategies[0];
        const optimalLaps = optimal.simulationLaps || [];
        const maxLaps = optimalLaps.length;
        const labels = Array.from({ length: maxLaps }, (_, i) => `${i + 1}`);

        const colors = ['#e10600', '#00f0ff', '#f59e0b', '#10b981', '#8b5cf6'];

        const datasets = strategies.map((strat, idx) => {
            const data = (strat.simulationLaps || []).map((l, i) => {
                const optCum = optimalLaps[i] ? optimalLaps[i].cumulativeTimeSeconds : l.cumulativeTimeSeconds;
                return parseFloat((l.cumulativeTimeSeconds - optCum).toFixed(2));
            });
            const color = colors[idx % colors.length];

            return {
                label: strat.strategyName,
                data: data,
                borderColor: color,
                borderWidth: 2,
                pointRadius: 0,
                tension: 0.2
            };
        });

        this.instances[canvasId] = new Chart(ctx, {
            type: 'line',
            data: { labels, datasets },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: {
                        labels: { color: '#94a3b8', font: { family: 'Inter', size: 11 } }
                    },
                    tooltip: {
                        callbacks: {
                            label: (c) => `${c.dataset.label}: ${c.parsed.y >= 0 ? '+' : ''}${c.parsed.y}s`
                        }
                    }
                },
                scales: {
                    x: {
                        title: { display: true, text: 'Lap Number', color: '#94a3b8' },
                        grid: { color: 'rgba(255, 255, 255, 0.05)' },
                        ticks: { color: '#64748b', maxTicksLimit: 12 }
                    },
                    y: {
                        title: { display: true, text: 'Gap vs Optimal (Seconds)', color: '#94a3b8' },
                        grid: { color: 'rgba(255, 255, 255, 0.05)' },
                        ticks: { color: '#64748b' }
                    }
                }
            }
        });
    },

    /**
     * 4. HTML Stint Timeline Generator
     */
    generateStintBarHtml(stints, totalLaps) {
        if (!stints || stints.length === 0) return '<div class="text-muted">No stint data</div>';

        const slicesHtml = stints.map(stint => {
            const pct = ((stint.totalStintLaps / totalLaps) * 100).toFixed(1);
            const compoundLower = stint.compound.toLowerCase();
            return `
                <div class="stint-bar-slice ${compoundLower}" style="width: ${pct}%;" 
                     title="Stint ${stint.stintNumber}: ${stint.compound} (Laps ${stint.startLap}-${stint.endLap}, ${stint.totalStintLaps} laps)">
                    <span>${stint.compound.charAt(0)}: ${stint.totalStintLaps}L</span>
                </div>
            `;
        }).join('');

        return `<div class="stint-bar-container">${slicesHtml}</div>`;
    }
};

