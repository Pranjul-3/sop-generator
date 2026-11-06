import { Search, X } from 'lucide-react';
import { TEXT } from '../../config/constants';

interface SearchInputProps {
  value: string;
  onChange: (value: string) => void;
  placeholder: string;
}

export function SearchInput({ value, onChange, placeholder }: SearchInputProps) {
  return (
    <div className="search">
      <Search size={16} aria-hidden="true" />
      <input
        className="search__input"
        type="search"
        placeholder={placeholder}
        aria-label={placeholder}
        value={value}
        onChange={(e) => onChange(e.target.value)}
      />
      {value && (
        <button type="button" className="search__clear" aria-label={TEXT.ui.clearSearch} onClick={() => onChange('')}>
          <X size={14} />
        </button>
      )}
    </div>
  );
}
