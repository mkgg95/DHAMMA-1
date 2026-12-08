import { Component, type ErrorInfo, type ReactNode } from 'react';
import { AlertCircle, RefreshCw } from 'lucide-react';

interface Props {
  children: ReactNode;
}

interface State {
  hasError: boolean;
  message: string;
}

export class ErrorBoundary extends Component<Props, State> {
  constructor(props: Props) {
    super(props);
    this.state = { hasError: false, message: '' };
  }

  static getDerivedStateFromError(error: Error): State {
    return {
      hasError: true,
      message: error?.message || 'မမျှော်လင့်ထားသော အမှားတစ်ခု ဖြစ်ပွားပါသည်။',
    };
  }

  componentDidCatch(error: Error, info: ErrorInfo): void {
    console.error('Dhamma Audio Pro ErrorBoundary:', error, info.componentStack);
  }

  render() {
    if (this.state.hasError) {
      const isPermission =
        this.state.message.includes('permission') ||
        this.state.message.includes('PERMISSION_DENIED');

      return (
        <div className="min-h-[100dvh] canvas-obsidian flex items-center justify-center p-6">
          <div className="glass-panel rounded-3xl max-w-md w-full p-7 text-center space-y-4">
            <AlertCircle className="w-8 h-8 text-amber-500 mx-auto" />
            <h1 className="text-lg font-semibold text-slate-900 dark:text-[#F2EFE9]">
              {isPermission ? 'ခွင့်ပြုချက် မလုံလောက်ပါ' : 'စာမျက်နှာ ပြသမှု အခက်အခဲရှိပါသည်'}
            </h1>
            <p className="text-xs text-slate-600 dark:text-[#A9A49A] leading-relaxed break-words">
              {isPermission
                ? 'ဤလုပ်ဆောင်ချက်အတွက် သက်ဆိုင်ရာ အကောင့်ဖြင့် ဝင်ရောက်ရန် လိုအပ်ပါသည်။'
                : 'အင်တာနက် ချိတ်ဆက်မှုကို စစ်ဆေးပြီး ပြန်လည်ဖွင့်ပေးပါ။'}
            </p>
            <button
              type="button"
              onClick={() => window.location.reload()}
              className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-[#D9A14A] text-[#0B0E12] text-xs font-semibold hover:bg-[#E5B363] transition-colors"
            >
              <RefreshCw className="w-3.5 h-3.5" />
              ပြန်လည်ဖွင့်ရန်
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}
