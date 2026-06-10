import { ConfigProvider, theme } from 'antd';
import zhCN from 'antd/locale/zh_CN';
import { EditorPage } from './pages/Editor/EditorPage';
import './styles/global.css';

function App() {
  return (
    <ConfigProvider
      locale={zhCN}
      theme={{
        algorithm: theme.darkAlgorithm,
        token: {
          colorPrimary: '#3b82f6',
          colorBgBase: '#0f172a',
          colorBgContainer: '#1e293b',
          colorBorder: 'rgba(255,255,255,0.08)',
          borderRadius: 8,
          fontFamily: "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif",
        },
      }}
    >
      <EditorPage />
    </ConfigProvider>
  );
}

export default App;
