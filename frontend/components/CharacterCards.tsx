'use client';

interface Character {
  id: number;
  name: string;
  appearance: string;
  personality: string;
  background: string;
}

interface CharacterCardsProps {
  characters: Character[];
}

export default function CharacterCards({ characters }: CharacterCardsProps) {
  return (
    <div>
      <h2 className="text-lg font-semibold mb-4">角色设定</h2>
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {characters.map((character) => (
          <div key={character.id} className="bg-white rounded-lg shadow p-4">
            <div className="flex items-center gap-3 mb-3">
              <div className="w-12 h-12 rounded-full bg-gradient-to-br from-purple-400 to-pink-400 flex items-center justify-center text-white font-bold text-lg">
                {character.name.charAt(0)}
              </div>
              <h3 className="font-semibold text-lg">{character.name}</h3>
            </div>

            <div className="space-y-3">
              <div>
                <p className="text-xs text-gray-400 uppercase tracking-wide">外貌</p>
                <p className="text-sm text-gray-600 mt-1">{character.appearance}</p>
              </div>
              <div>
                <p className="text-xs text-gray-400 uppercase tracking-wide">性格</p>
                <p className="text-sm text-gray-600 mt-1">{character.personality}</p>
              </div>
              {character.background && (
                <div>
                  <p className="text-xs text-gray-400 uppercase tracking-wide">背景</p>
                  <p className="text-sm text-gray-600 mt-1">{character.background}</p>
                </div>
              )}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
