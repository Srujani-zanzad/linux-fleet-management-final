import { BrowserRouter, Routes, Route } from 'react-router-dom';
import Layout from './components/Layout';
import Dashboard from './pages/Dashboard';
import OnboardNode from './pages/OnboardNode';
import NodeDetail from './pages/NodeDetail';

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<Layout />}>
          <Route index element={<Dashboard />} />
          <Route path="nodes/onboard" element={<OnboardNode />} />
          <Route path="nodes/:id" element={<NodeDetail />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}




