import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Line,
  LineChart,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { CHART_COLORS } from '@/utils/constants';
import { EmptyState } from '@/components/ui';

export interface ChartDatum {
  name: string;
  value: number;
}

/**
 * Turns a backend breakdown (`{ SUBMITTED: 4, CLOSED: 1 }`) into chart data,
 * translating each key through `label` so the axis reads in the user's language
 * while the underlying values stay the API's enum names.
 */
export function toChartData(
  breakdown: Record<string, number> | undefined,
  translate: (value: string) => string,
): ChartDatum[] {
  if (!breakdown) return [];
  return Object.entries(breakdown)
    .filter(([, value]) => value > 0)
    .map(([key, value]) => ({ name: translate(key), value }));
}

const AXIS = { fontSize: 11, fill: '#64748b' };

function NoData({ label }: { label: string }) {
  return <EmptyState title={label} />;
}

export function BarChartCard({ data, emptyLabel }: { data: ChartDatum[]; emptyLabel: string }) {
  if (data.length === 0) return <NoData label={emptyLabel} />;
  return (
    <ResponsiveContainer width="100%" height={260}>
      <BarChart data={data} margin={{ top: 8, right: 8, left: -18, bottom: 4 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
        <XAxis dataKey="name" tick={AXIS} interval={0} angle={-18} textAnchor="end" height={62} />
        <YAxis tick={AXIS} allowDecimals={false} />
        <Tooltip cursor={{ fill: '#f1f5f9' }} />
        <Bar dataKey="value" radius={[4, 4, 0, 0]}>
          {data.map((entry, index) => (
            <Cell key={entry.name} fill={CHART_COLORS[index % CHART_COLORS.length]} />
          ))}
        </Bar>
      </BarChart>
    </ResponsiveContainer>
  );
}

export function PieChartCard({ data, emptyLabel }: { data: ChartDatum[]; emptyLabel: string }) {
  if (data.length === 0) return <NoData label={emptyLabel} />;
  return (
    <ResponsiveContainer width="100%" height={260}>
      <PieChart>
        <Pie data={data} dataKey="value" nameKey="name" innerRadius={52} outerRadius={86} paddingAngle={2}>
          {data.map((entry, index) => (
            <Cell key={entry.name} fill={CHART_COLORS[index % CHART_COLORS.length]} />
          ))}
        </Pie>
        <Tooltip />
        <Legend wrapperStyle={{ fontSize: 11 }} />
      </PieChart>
    </ResponsiveContainer>
  );
}

export function LineChartCard({ data, emptyLabel }: { data: ChartDatum[]; emptyLabel: string }) {
  if (data.length === 0) return <NoData label={emptyLabel} />;
  return (
    <ResponsiveContainer width="100%" height={260}>
      <LineChart data={data} margin={{ top: 8, right: 8, left: -18, bottom: 4 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
        <XAxis dataKey="name" tick={AXIS} />
        <YAxis tick={AXIS} allowDecimals={false} />
        <Tooltip />
        <Line type="monotone" dataKey="value" stroke={CHART_COLORS[0]} strokeWidth={2} dot={{ r: 3 }} />
      </LineChart>
    </ResponsiveContainer>
  );
}
