program Prei_24;

uses
  Forms,
  Rei_24 in 'REI_24.PAS' {Rei40_24};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_24, Rei40_24);
  Application.Run;
end.
