import React from 'react';
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';
import { BurndownChartData } from '../types/sprint';

interface BurndownChartProps {
  data: BurndownChartData[];
}

const BurndownChart: React.FC<BurndownChartProps> = ({ data }) => {
  return (
    <ResponsiveContainer width="100%" height={300}>
      <LineChart data={data}>
        <CartesianGrid strokeDasharray="3 3" />
        <XAxis dataKey="date" />
        <YAxis />
        <Tooltip />
        <Line type="monotone" dataKey="idealProgress" stroke="#8884d8" name="Ideal" strokeDasharray="5 5" />
        <Line type="monotone" dataKey="actualProgress" stroke="#82ca9d" name="Actual" strokeWidth={2} />
      </LineChart>
    </ResponsiveContainer>
  );
};

export default BurndownChart;