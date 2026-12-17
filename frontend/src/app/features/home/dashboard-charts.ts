import { ApexOptions } from 'ng-apexcharts';

/**
 * Graficos de los tableros, con el estilo de la plantilla (barras redondeadas, ejes suaves,
 * tooltip oscuro). Paleta categorica validada para daltonismo, en orden fijo: azul de la marca,
 * naranja, verde azulado, ambar, violeta. Naranja y ambar tienen poco contraste sobre blanco,
 * por eso cada grafico va con leyenda o valores visibles.
 */
export const CHART_COLORS = ['#4570EA', '#f47230', '#00a383', '#d99400', '#7460EE'];

const AXIS_TEXT = '#7c8fac';

/** Opciones completas que se pasan a <apx-chart> (todas presentes para no repetir el null-check). */
export type ChartOptions = Required<
  Pick<
    ApexOptions,
    'series' | 'chart' | 'xaxis' | 'yaxis' | 'colors' | 'plotOptions' | 'dataLabels' | 'legend' | 'tooltip' | 'grid' | 'stroke' | 'fill' | 'labels'
  >
>;

export function money(value: number): string {
  return '$' + (value ?? 0).toLocaleString('es-EC', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function compactMoney(value: number): string {
  return value >= 1000 ? '$' + (value / 1000).toLocaleString('es-EC', { maximumFractionDigits: 1 }) + 'k' : '$' + Math.round(value);
}

/** "2026-12-17" -> "17/12"; se arma a mano para no depender de la zona horaria. */
export function shortDay(iso: string): string {
  const [, m, d] = iso.split('-');
  return `${d}/${m}`;
}

const WEEKDAYS = ['dom', 'lun', 'mar', 'mie', 'jue', 'vie', 'sab'];

export function weekday(iso: string): string {
  const [y, m, d] = iso.split('-').map(Number);
  return WEEKDAYS[new Date(y, m - 1, d).getDay()];
}

function base(): ChartOptions {
  return {
    series: [],
    labels: [],
    chart: { type: 'bar', height: 320, fontFamily: 'inherit', foreColor: AXIS_TEXT, toolbar: { show: false } },
    xaxis: { axisBorder: { show: false }, axisTicks: { show: false } },
    yaxis: {},
    colors: CHART_COLORS,
    plotOptions: {},
    dataLabels: { enabled: false },
    legend: { show: false },
    tooltip: { theme: 'dark' },
    grid: { borderColor: 'rgba(0,0,0,0.08)', strokeDashArray: 3, xaxis: { lines: { show: false } } },
    stroke: { show: false },
    fill: { opacity: 1 },
  };
}

/**
 * Barras verticales por dia. stacked: los segmentos se apilan (cobrado + credito = total del dia).
 * formatter da el texto de los valores en ejes y tooltip.
 */
export function dailyBars(
  categories: string[],
  series: { name: string; data: number[] }[],
  opts: { stacked?: boolean; height?: number; formatter?: (v: number) => string; colors?: string[] } = {}
): ChartOptions {
  const fmt = opts.formatter ?? money;
  const b = base();
  return {
    ...b,
    // Un dia sin valor va como null: un 0 dibuja una raya en la base.
    series: series.map((s) => ({ ...s, data: s.data.map((v) => (v ? v : null)) })),
    colors: opts.colors ?? CHART_COLORS,
    chart: { ...b.chart, type: 'bar', height: opts.height ?? 320, stacked: !!opts.stacked },
    plotOptions: {
      bar: {
        columnWidth: series.length > 1 && !opts.stacked ? '55%' : '40%',
        borderRadius: 4,
        borderRadiusApplication: 'end',
        borderRadiusWhenStacked: 'last',
      },
    },
    // Separacion de 2px entre segmentos y barras vecinas, del color de la tarjeta.
    stroke: { show: true, width: 2, colors: ['transparent'] },
    legend: { show: series.length > 1, position: 'top', horizontalAlign: 'right' },
    xaxis: { ...b.xaxis, categories },
    yaxis: { labels: { formatter: (v: number) => (opts.formatter ? fmt(v) : compactMoney(v)) } },
    tooltip: { theme: 'dark', shared: true, intersect: false, y: { formatter: (v: number | null) => fmt(v ?? 0) } },
  };
}

/** Barras horizontales (ranking): una sola serie, valores escritos al final de cada barra. */
export function rankingBars(labels: string[], values: number[], formatter: (v: number) => string = money): ChartOptions {
  const b = base();
  return {
    ...b,
    series: [{ name: 'Ventas', data: values }],
    chart: { ...b.chart, type: 'bar', height: Math.max(160, labels.length * 52) },
    plotOptions: {
      bar: { horizontal: true, barHeight: '45%', borderRadius: 4, borderRadiusApplication: 'end', dataLabels: { position: 'top' } },
    },
    dataLabels: {
      enabled: true,
      formatter: (v: number) => formatter(v),
      offsetX: 8,
      textAnchor: 'start',
      style: { colors: ['#2a3547'], fontWeight: 600, fontSize: '12px' },
    },
    xaxis: { ...b.xaxis, categories: labels, labels: { show: false } },
    yaxis: { labels: { style: { fontSize: '13px' }, maxWidth: 160 } },
    grid: { ...b.grid, show: false, padding: { right: 60 } },
    tooltip: { theme: 'dark', y: { formatter: (v: number) => formatter(v) } },
  };
}

/** Dona con el total en el centro, como "Yearly Breakup" de la plantilla. La leyenda va en HTML. */
export function donut(labels: string[], values: number[], centerLabel: string, formatter: (v: number) => string = money): ChartOptions {
  const b = base();
  return {
    ...b,
    series: values,
    labels,
    chart: { ...b.chart, type: 'donut', height: 220 },
    plotOptions: {
      pie: {
        donut: {
          size: '72%',
          labels: {
            show: true,
            name: { show: true, offsetY: 18, fontSize: '13px' },
            value: { show: true, offsetY: -14, fontSize: '20px', fontWeight: 600, color: '#2a3547', formatter: (v: string) => formatter(Number(v)) },
            total: { show: true, showAlways: true, label: centerLabel, fontSize: '13px', color: AXIS_TEXT,
              formatter: (w: { globals: { seriesTotals: number[] } }) => formatter(w.globals.seriesTotals.reduce((a, c) => a + c, 0)) },
          },
        },
      },
    },
    // Anillo de 2px del color de la tarjeta entre porciones.
    stroke: { show: true, width: 2, colors: ['#ffffff'] },
    tooltip: { theme: 'dark', fillSeriesColor: false, y: { formatter: (v: number) => formatter(v) } },
  };
}

/** Linea de area minima (sparkline) para la tarjeta de ventas del mes, como "Monthly Earnings". */
export function sparkArea(categories: string[], values: number[]): ChartOptions {
  const b = base();
  return {
    ...b,
    series: [{ name: 'Ventas', data: values }],
    chart: { ...b.chart, type: 'area', height: 80, sparkline: { enabled: true } },
    colors: [CHART_COLORS[0]],
    stroke: { show: true, curve: 'smooth', width: 2 },
    fill: { type: 'gradient', gradient: { shadeIntensity: 0, opacityFrom: 0.25, opacityTo: 0, stops: [0, 100] } },
    xaxis: { ...b.xaxis, categories },
    tooltip: { theme: 'dark', x: { show: true }, y: { formatter: (v: number) => money(v) }, marker: { show: false } },
  };
}
